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
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 6)
public class ReplayProtectionFilter extends OncePerRequestFilter {

	public static final String NONCE_HEADER = "X-Nonce";
	public static final String TIMESTAMP_HEADER = "X-Request-Timestamp";

	private static final Set<String> MUTATING_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");
	private static final int MAX_NONCE_LENGTH = 128;

	private final AppSecurityProperties properties;
	private final Messages messages;
	private final Map<String, Long> seenNonces = new ConcurrentHashMap<>();

	public ReplayProtectionFilter(AppSecurityProperties properties, Messages messages) {
		this.properties = properties;
		this.messages = messages;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		if (!properties.getReplay().isEnabled()
				|| !request.getRequestURI().startsWith("/api/")
				|| !MUTATING_METHODS.contains(request.getMethod())) {
			filterChain.doFilter(request, response);
			return;
		}
		String nonce = request.getHeader(NONCE_HEADER);
		if (nonce == null || nonce.isBlank() || nonce.length() > MAX_NONCE_LENGTH) {
			writeError(response, HttpStatus.BAD_REQUEST, "error.replay.nonce.required");
			return;
		}
		String timestamp = request.getHeader(TIMESTAMP_HEADER);
		if (timestamp != null && !timestamp.isBlank() && !isTimestampFresh(timestamp)) {
			writeError(response, HttpStatus.BAD_REQUEST, "error.replay.timestamp.invalid");
			return;
		}
		long now = System.currentTimeMillis();
		long ttlMillis = properties.getReplay().getNonceTtlSeconds() * 1000;
		Long previous = seenNonces.putIfAbsent(nonce, now + ttlMillis);
		if (previous != null && previous > now) {
			writeError(response, HttpStatus.CONFLICT, "error.replay.nonce.duplicate");
			return;
		}
		evictExpired(now);
		filterChain.doFilter(request, response);
	}

	private boolean isTimestampFresh(String timestamp) {
		try {
			long value = Long.parseLong(timestamp.trim());
			long skewMillis = properties.getReplay().getMaxClockSkewSeconds() * 1000;
			return Math.abs(System.currentTimeMillis() - value) <= skewMillis;
		} catch (NumberFormatException ex) {
			return false;
		}
	}

	private void evictExpired(long now) {
		if (seenNonces.size() <= properties.getReplay().getMaxTrackedNonces()) {
			return;
		}
		Iterator<Map.Entry<String, Long>> iterator = seenNonces.entrySet().iterator();
		while (iterator.hasNext()) {
			if (iterator.next().getValue() <= now) {
				iterator.remove();
			}
		}
	}

	private void writeError(HttpServletResponse response, HttpStatus status, String messageKey)
			throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write("{\"status\":" + status.value() + ",\"message\":\""
				+ messages.get(messageKey).replace("\"", "'") + "\"}");
	}
}
