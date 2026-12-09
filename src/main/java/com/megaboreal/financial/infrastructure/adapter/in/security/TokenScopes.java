package com.megaboreal.financial.infrastructure.adapter.in.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

@Component
public class TokenScopes {

	public Set<String> currentScopes() {
		return bearerJwt().map(this::extractScopes).orElse(Set.of());
	}

	public boolean hasScope(String scope) {
		return currentScopes().contains(scope);
	}

	public boolean hasAnyScope(String... scopes) {
		Set<String> current = currentScopes();
		for (String scope : scopes) {
			if (current.contains(scope)) {
				return true;
			}
		}
		return false;
	}

	private Optional<Jwt> bearerJwt() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
			return Optional.of(jwtAuthentication.getToken());
		}
		return Optional.empty();
	}

	private Set<String> extractScopes(Jwt jwt) {
		Set<String> scopes = new LinkedHashSet<>();
		String scopeClaim = jwt.getClaimAsString("scope");
		if (scopeClaim != null && !scopeClaim.isBlank()) {
			for (String scope : scopeClaim.split("\\s+")) {
				if (!scope.isBlank()) {
					scopes.add(scope);
				}
			}
		}
		Object scpClaim = jwt.getClaims().get("scp");
		if (scpClaim instanceof Collection<?> collection) {
			for (Object item : collection) {
				if (item != null) {
					scopes.add(item.toString());
				}
			}
		}
		return scopes;
	}
}
