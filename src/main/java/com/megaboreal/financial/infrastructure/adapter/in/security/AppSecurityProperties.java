package com.megaboreal.financial.infrastructure.adapter.in.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.security")
public class AppSecurityProperties {

	private Oidc oidc = new Oidc();
	private String jwtAudience = "";
	private String authenticationApiBaseUrl = "http://localhost:8080";
	private Cors cors = new Cors();
	private RateLimit rateLimit = new RateLimit();
	private Replay replay = new Replay();

	public Oidc getOidc() {
		return oidc;
	}

	public void setOidc(Oidc oidc) {
		this.oidc = oidc;
	}

	public String getJwtAudience() {
		return jwtAudience;
	}

	public void setJwtAudience(String jwtAudience) {
		this.jwtAudience = jwtAudience;
	}

	public String getAuthenticationApiBaseUrl() {
		return authenticationApiBaseUrl;
	}

	public void setAuthenticationApiBaseUrl(String authenticationApiBaseUrl) {
		this.authenticationApiBaseUrl = authenticationApiBaseUrl;
	}

	public Cors getCors() {
		return cors;
	}

	public void setCors(Cors cors) {
		this.cors = cors;
	}

	public RateLimit getRateLimit() {
		return rateLimit;
	}

	public void setRateLimit(RateLimit rateLimit) {
		this.rateLimit = rateLimit;
	}

	public Replay getReplay() {
		return replay;
	}

	public void setReplay(Replay replay) {
		this.replay = replay;
	}

	public static class Oidc {

		private String issuerUri = "";
		private String jwkSetUri = "";

		public String getIssuerUri() {
			return issuerUri;
		}

		public void setIssuerUri(String issuerUri) {
			this.issuerUri = issuerUri;
		}

		public String getJwkSetUri() {
			return jwkSetUri;
		}

		public void setJwkSetUri(String jwkSetUri) {
			this.jwkSetUri = jwkSetUri;
		}
	}

	public static class Cors {

		private java.util.List<String> allowedOrigins = java.util.List.of();
		private long maxAgeSeconds = 3600;

		public java.util.List<String> getAllowedOrigins() {
			return allowedOrigins;
		}

		public void setAllowedOrigins(java.util.List<String> allowedOrigins) {
			this.allowedOrigins = allowedOrigins;
		}

		public long getMaxAgeSeconds() {
			return maxAgeSeconds;
		}

		public void setMaxAgeSeconds(long maxAgeSeconds) {
			this.maxAgeSeconds = maxAgeSeconds;
		}
	}

	public static class RateLimit {

		private boolean enabled = true;
		private int maxRequests = 300;
		private long windowSeconds = 60;

		public boolean isEnabled() {
			return enabled;
		}

		public void setEnabled(boolean enabled) {
			this.enabled = enabled;
		}

		public int getMaxRequests() {
			return maxRequests;
		}

		public void setMaxRequests(int maxRequests) {
			this.maxRequests = maxRequests;
		}

		public long getWindowSeconds() {
			return windowSeconds;
		}

		public void setWindowSeconds(long windowSeconds) {
			this.windowSeconds = windowSeconds;
		}
	}

	public static class Replay {

		private boolean enabled = true;
		private long nonceTtlSeconds = 600;
		private long maxClockSkewSeconds = 300;
		private int maxTrackedNonces = 100_000;

		public boolean isEnabled() {
			return enabled;
		}

		public void setEnabled(boolean enabled) {
			this.enabled = enabled;
		}

		public long getNonceTtlSeconds() {
			return nonceTtlSeconds;
		}

		public void setNonceTtlSeconds(long nonceTtlSeconds) {
			this.nonceTtlSeconds = nonceTtlSeconds;
		}

		public long getMaxClockSkewSeconds() {
			return maxClockSkewSeconds;
		}

		public void setMaxClockSkewSeconds(long maxClockSkewSeconds) {
			this.maxClockSkewSeconds = maxClockSkewSeconds;
		}

		public int getMaxTrackedNonces() {
			return maxTrackedNonces;
		}

		public void setMaxTrackedNonces(int maxTrackedNonces) {
			this.maxTrackedNonces = maxTrackedNonces;
		}
	}
}
