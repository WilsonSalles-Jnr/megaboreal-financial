package com.megaboreal.financial.infrastructure.adapter.out.i18n;

import com.megaboreal.financial.domain.port.out.Messages;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SpringMessagesAdapter implements Messages {

	private final MessageSource messageSource;

	public SpringMessagesAdapter(MessageSource messageSource) {
		this.messageSource = messageSource;
	}

	@Override
	public String get(String code, Object... args) {
		return messageSource.getMessage(code, args, LocaleContextHolder.getLocale());
	}
}
