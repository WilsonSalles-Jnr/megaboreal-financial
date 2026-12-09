package com.megaboreal.financial.infrastructure.adapter.in.security;

import com.megaboreal.financial.domain.port.out.Messages;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class RateLimitFilter extends OncePerRequestFilter {

	private static final int MAX_TRACKED_KEYS = 50_000;

	private final AppSecurityProperties properties;
	private final Messages messages;
	private final Map<String, Window> windows = new ConcurrentHashMap<>();

	public RateLimitFilter(AppSecurityProperties properties, Messages messages) {
		this.properties = properties;
		this.messages = messages;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		if (!properties.getRateLimit().isEnabled() || !request.getRequestURI().startsWith("/api/")) {
			filterChain.doFilter(request, response);
			return;
		}
		String key = clientKey(request);
		long now = System.currentTimeMillis();
		long windowMillis = properties.getRateLimit().getWindowSeconds() * 1000;
		Window window = windows.compute(key, (k, existing) -> {
			if (existing == null || now - existing.windowStart >= windowMillis) {
				return new Window(now, new AtomicInteger(0));
			}
			return existing;
		});
		if (window.count.incrementAndGet() > properties.getRateLimit().getMaxRequests()) {
			writeTooManyRequests(response);
			return;
		}
		filterChain.doFilter(request, response);
	}

	private String clientKey(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			return forwarded.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}

	private void evictExpired(long now, long windowMillis) {
		if (windows.size() <= MAX_TRACKED_KEYS) {
			return;
		}
		Iterator<Map.Entry<String, Window>> iterator = windows.entrySet().iterator();
		while (iterator.hasNext()) {
			if (now - iterator.next().getValue().windowStart >= windowMillis) {
				iterator.remove();
			}
		}
	}

	private void writeTooManyRequests(HttpServletResponse response) throws IOException {
		response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write("{\"status\":429,\"message\":\""
				+ messages.get("error.rate.limit.exceeded").replace("\"", "'") + "\"}");
	}

	private record Window(long windowStart, AtomicInteger count) {
	}
}
