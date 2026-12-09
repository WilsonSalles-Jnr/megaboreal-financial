package com.megaboreal.financial.infrastructure.adapter.out.authentication;

import com.megaboreal.financial.domain.model.IdentityProfile;
import com.megaboreal.financial.domain.model.OrganizationMembership;
import com.megaboreal.financial.domain.port.out.IdentityGateway;
import com.megaboreal.financial.infrastructure.adapter.in.security.AppSecurityProperties;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
@Scope(scopeName = "request", proxyMode = ScopedProxyMode.TARGET_CLASS)
public class AuthenticationApiIdentityAdapter implements IdentityGateway {

	private final RestClient restClient;
	private IdentityProfile cached;
	private boolean loaded;

	public AuthenticationApiIdentityAdapter(AppSecurityProperties properties) {
		this.restClient = RestClient.builder()
				.baseUrl(properties.getAuthenticationApiBaseUrl())
				.build();
	}

	@Override
	public Optional<IdentityProfile> findCurrentIdentity() {
		if (!loaded) {
			cached = load();
			loaded = true;
		}
		return Optional.ofNullable(cached);
	}

	private IdentityProfile load() {
		String token = bearerToken();
		if (token == null || token.isBlank()) {
			return null;
		}
		try {
			AuthenticationMeResponse response = restClient.get()
					.uri("/api/me")
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
					.retrieve()
					.body(AuthenticationMeResponse.class);
			if (response == null) {
				return null;
			}
			IdentityProfile profile = new IdentityProfile();
			profile.setUserId(response.id());
			profile.setSubject(subject());
			profile.setDisplayName(response.displayName());
			profile.setEmail(response.email());
			profile.setStatus(response.status());
			profile.setMemberships(response.memberships() == null ? List.of()
					: response.memberships().stream().map(this::toMembership).toList());
			return profile;
		} catch (RestClientException ex) {
			return null;
		}
	}

	private OrganizationMembership toMembership(AuthenticationMeResponse.MembershipSummary summary) {
		OrganizationMembership membership = new OrganizationMembership();
		membership.setMembershipId(summary.membershipId());
		membership.setOrganizationId(summary.organizationId());
		membership.setOrganizationName(summary.organizationName());
		membership.setStatus(summary.status());
		membership.setRoles(summary.roles() == null ? Set.of() : Set.copyOf(summary.roles()));
		membership.setPermissions(summary.permissions() == null ? Set.of()
				: Set.copyOf(summary.permissions()));
		return membership;
	}

	private String subject() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
			return jwtAuthentication.getToken().getSubject();
		}
		return null;
	}

	private String bearerToken() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication instanceof BearerTokenAuthentication bearerTokenAuthentication) {
			return bearerTokenAuthentication.getToken().getTokenValue();
		}
		if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
			Jwt jwt = jwtAuthentication.getToken();
			return jwt.getTokenValue();
		}
		if (authentication != null && authentication.getCredentials() instanceof String token) {
			return token;
		}
		return null;
	}
}
