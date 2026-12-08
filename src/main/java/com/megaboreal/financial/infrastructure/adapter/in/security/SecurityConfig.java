package com.megaboreal.financial.infrastructure.adapter.in.security;

import com.megaboreal.financial.domain.port.out.Messages;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	private final Messages messages;

	public SecurityConfig(Messages messages) {
		this.messages = messages;
	}

	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		return http
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> {
				}))
				.authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
				.exceptionHandling(e -> e
						.authenticationEntryPoint(unauthorizedEntryPoint())
						.accessDeniedHandler(forbiddenHandler()))
				.build();
	}

	private AuthenticationEntryPoint unauthorizedEntryPoint() {
		return (request, response, authEx) -> writeError(response, HttpStatus.UNAUTHORIZED,
				messages.get("error.unauthenticated"));
	}

	private AccessDeniedHandler forbiddenHandler() {
		return (request, response, accessDeniedEx) -> writeError(response, HttpStatus.FORBIDDEN,
				messages.get("error.forbidden"));
	}

	private void writeError(HttpServletResponse response, HttpStatus status, String message)
			throws java.io.IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write("{\"status\":" + status.value() + ",\"message\":\""
				+ message.replace("\"", "'") + "\"}");
	}
}
