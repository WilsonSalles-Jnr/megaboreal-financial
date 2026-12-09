package com.megaboreal.financial.infrastructure.adapter.in.web;

import com.megaboreal.financial.domain.port.out.RequestMetadata;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
public class ServletRequestMetadataAdapter implements RequestMetadata {

	private static final String ORIGIN_SERVICE_HEADER = "X-Origin-Service";

	@Override
	public String correlationId() {
		return MDC.get(CorrelationIdFilter.MDC_CORRELATION_ID);
	}

	@Override
	public String clientIp() {
		HttpServletRequest request = currentRequest();
		return request != null ? request.getRemoteAddr() : null;
	}

	@Override
	public String originService() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
			Jwt jwt = jwtAuthentication.getToken();
			String clientId = jwt.getClaimAsString("client_id");
			if (clientId != null && !clientId.isBlank()) {
				return clientId;
			}
			String authorizedParty = jwt.getClaimAsString("azp");
			if (authorizedParty != null && !authorizedParty.isBlank()) {
				return authorizedParty;
			}
		}
		HttpServletRequest request = currentRequest();
		if (request != null) {
			String header = request.getHeader(ORIGIN_SERVICE_HEADER);
			if (header != null && !header.isBlank() && header.length() <= 100) {
				return header;
			}
		}
		return null;
	}

	private HttpServletRequest currentRequest() {
		if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
			return attributes.getRequest();
		}
		return null;
	}
}
