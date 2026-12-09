package com.megaboreal.financial;

import com.megaboreal.financial.infrastructure.adapter.in.security.AudienceValidator;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtDecoderValidationTest {

	private static final String ISSUER = "https://idp.test/realms/megaboreal";
	private static final String AUDIENCE = "financial-api";

	private static RSAPrivateKey privateKey;
	private static RSAPublicKey publicKey;
	private static JwtEncoder encoder;
	private static NimbusJwtDecoder decoder;

	@BeforeAll
	static void setUp() throws Exception {
		KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
		generator.initialize(2048);
		KeyPair keyPair = generator.generateKeyPair();
		privateKey = (RSAPrivateKey) keyPair.getPrivate();
		publicKey = (RSAPublicKey) keyPair.getPublic();
		RSAKey rsaKey = new RSAKey.Builder(publicKey).privateKey(privateKey).build();
		encoder = new NimbusJwtEncoder(new ImmutableJWKSet(new JWKSet(rsaKey)));
		decoder = NimbusJwtDecoder.withPublicKey(publicKey).build();
		OAuth2TokenValidator<Jwt> issuerAndTimestamp =
				JwtValidators.createDefaultWithIssuer(ISSUER);
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				List.of(issuerAndTimestamp, new AudienceValidator(AUDIENCE))));
	}

	private static JwtClaimsSet.Builder baseClaims() {
		Instant now = Instant.now();
		return JwtClaimsSet.builder()
				.issuer(ISSUER)
				.subject(UUID.randomUUID().toString())
				.audience(List.of(AUDIENCE))
				.issuedAt(now)
				.expiresAt(now.plusSeconds(300));
	}

	private static String sign(JwtClaimsSet claims) {
		return encoder.encode(JwtEncoderParameters.from(
				JwsHeader.with(SignatureAlgorithm.RS256).build(), claims)).getTokenValue();
	}

	@Test
	void acceptsValidToken() {
		Jwt jwt = decoder.decode(sign(baseClaims().build()));
		assertThat(jwt.getIssuer().toString()).isEqualTo(ISSUER);
	}

	@Test
	void rejectsExpiredToken() {
		Instant past = Instant.now().minusSeconds(3600);
		JwtClaimsSet claims = baseClaims()
				.issuedAt(past)
				.expiresAt(past.plusSeconds(60))
				.build();
		assertThatThrownBy(() -> decoder.decode(sign(claims))).isInstanceOf(Exception.class);
	}

	@Test
	void rejectsWrongAudience() {
		JwtClaimsSet claims = baseClaims().audience(List.of("other-api")).build();
		assertThatThrownBy(() -> decoder.decode(sign(claims))).isInstanceOf(Exception.class);
	}

	@Test
	void rejectsWrongIssuer() {
		JwtClaimsSet claims = baseClaims().issuer("https://evil.test").build();
		assertThatThrownBy(() -> decoder.decode(sign(claims))).isInstanceOf(Exception.class);
	}

	@Test
	void rejectsMissingAudience() {
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(ISSUER)
				.subject(UUID.randomUUID().toString())
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(300))
				.build();
		assertThatThrownBy(() -> decoder.decode(sign(claims))).isInstanceOf(Exception.class);
	}
}
