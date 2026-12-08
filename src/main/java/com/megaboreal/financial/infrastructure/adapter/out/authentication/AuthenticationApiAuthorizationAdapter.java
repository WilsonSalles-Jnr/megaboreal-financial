package com.megaboreal.financial.infrastructure.adapter.out.authentication;

import com.megaboreal.financial.domain.port.out.AuthorizationGateway;
import com.megaboreal.financial.infrastructure.adapter.in.security.AppSecurityProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthentication;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Set;
import java.util.UUID;

@Component
public class AuthenticationApiAuthorizationAdapter implements AuthorizationGateway {

	private final RestClient restClient;

	public AuthenticationApiAuthorizationAdapter(AppSecurityProperties properties) {
		this.restClient = RestClient.builder()
				.baseUrl(properties.getAuthenticationApiBaseUrl())
				.build();
	}

	@Override
	public Set<String> findPermissions(UUID organizationId) {
		String token = bearerToken();
		if (token == null || token.isBlank()) {
			return Set.of();
		}

		try {
			AuthenticationMeResponse response = restClient.get()
					.uri("/api/me")
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
					.retrieve()
					.body(AuthenticationMeResponse.class);
			if (response == null || response.memberships() == null) {
				return Set.of();
			}
			return response.memberships().stream()
					.filter(membership -> organizationId.equals(membership.organizationId()))
					.filter(membership -> "ACTIVE".equalsIgnoreCase(membership.status()))
					.findFirst()
					.map(membership -> membership.permissions() == null
							? Set.<String>of()
							: Set.copyOf(membership.permissions()))
					.orElse(Set.of());
		} catch (RestClientException ex) {
			return Set.of();
		}
	}

	private String bearerToken() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication instanceof BearerTokenAuthentication bearerTokenAuthentication) {
			return bearerTokenAuthentication.getToken().getTokenValue();
		}
		if (authentication != null && authentication.getCredentials() instanceof String token) {
			return token;
		}
		return null;
	}
}
