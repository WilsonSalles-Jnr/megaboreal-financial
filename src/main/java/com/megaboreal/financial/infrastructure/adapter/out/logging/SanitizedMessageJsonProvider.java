package com.megaboreal.financial.infrastructure.adapter.out.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import com.fasterxml.jackson.core.JsonGenerator;
import net.logstash.logback.composite.loggingevent.MessageJsonProvider;

import java.io.IOException;
import java.util.regex.Pattern;

public class SanitizedMessageJsonProvider extends MessageJsonProvider {

	private static final Pattern BEARER_TOKEN =
			Pattern.compile("(?i)bearer\\s+[A-Za-z0-9._~+/=-]{8,}");
	private static final Pattern JWT =
			Pattern.compile("eyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]*");
	private static final Pattern SECRET_FIELD = Pattern.compile(
			"(?i)(\"(?:password|passwd|secret|token|access_token|refresh_token|client_secret|authorization)\"\\s*:\\s*\")[^\"]{4,}(\")",
			Pattern.CASE_INSENSITIVE);

	@Override
	public void writeTo(JsonGenerator generator, ILoggingEvent event) throws IOException {
		generator.writeStringField("message", sanitize(event.getFormattedMessage()));
	}

	private String sanitize(String message) {
		if (message == null || message.isEmpty()) {
			return message;
		}
		String sanitized = BEARER_TOKEN.matcher(message).replaceAll("Bearer ***");
		sanitized = JWT.matcher(sanitized).replaceAll("***");
		return SECRET_FIELD.matcher(sanitized).replaceAll("$1***$2");
	}
}
