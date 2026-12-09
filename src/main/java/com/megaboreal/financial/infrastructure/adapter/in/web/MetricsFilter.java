package com.megaboreal.financial.infrastructure.adapter.in.web;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class MetricsFilter extends OncePerRequestFilter {

	private final MeterRegistry meterRegistry;

	public MetricsFilter(MeterRegistry meterRegistry) {
		this.meterRegistry = meterRegistry;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String path = request.getRequestURI();
		if (path.startsWith("/actuator")) {
			filterChain.doFilter(request, response);
			return;
		}
		long start = System.nanoTime();
		try {
			filterChain.doFilter(request, response);
		} finally {
			record(request, response, start);
		}
	}

	private void record(HttpServletRequest request, HttpServletResponse response, long startNanos) {
		String route = route(request);
		int status = response.getStatus();
		Tags tags = Tags.of(
				"method", request.getMethod(),
				"route", route,
				"status", String.valueOf(status));
		Timer.builder("financial_api_request_duration")
				.tags(tags)
				.register(meterRegistry)
				.record(System.nanoTime() - startNanos, TimeUnit.NANOSECONDS);
		meterRegistry.counter("financial_api_requests_total", tags).increment();
		if (status >= 500) {
			meterRegistry.counter("financial_api_errors_total", tags).increment();
		}
	}

	private String route(HttpServletRequest request) {
		Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
		return pattern instanceof String text && !text.isBlank() ? text : "unmatched";
	}
}
