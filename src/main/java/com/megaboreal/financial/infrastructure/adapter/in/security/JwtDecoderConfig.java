package com.megaboreal.financial.infrastructure.adapter.in.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class JwtDecoderConfig {

	@Bean
	public JwtDecoder jwtDecoder(AppSecurityProperties properties) {
		String jwkSetUri = properties.getOidc().getJwkSetUri();
		String issuerUri = properties.getOidc().getIssuerUri();

		NimbusJwtDecoder decoder;
		if (jwkSetUri != null && !jwkSetUri.isBlank()) {
			decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
		} else if (issuerUri != null && !issuerUri.isBlank()) {
			decoder = NimbusJwtDecoder.withIssuerLocation(issuerUri).build();
		} else {
			throw new IllegalStateException(
					"OIDC not configured: set OIDC_JWK_SET_URI or OIDC_ISSUER_URI");
		}

		List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
		validators.add(JwtValidators.createDefault());
		if (issuerUri != null && !issuerUri.isBlank()) {
			validators.add(JwtValidators.createDefaultWithIssuer(issuerUri));
		}
		String audience = properties.getJwtAudience();
		if (audience != null && !audience.isBlank()) {
			validators.add(new AudienceValidator(audience));
		}
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(validators));
		return decoder;
	}
}
