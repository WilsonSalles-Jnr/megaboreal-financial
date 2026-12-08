package com.megaboreal.financial.application.service;

import com.megaboreal.financial.domain.exception.ForbiddenException;
import com.megaboreal.financial.domain.port.out.AuthorizationGateway;
import com.megaboreal.financial.domain.port.out.Messages;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;

@Service
public class AuthorizationService {

	private final AuthorizationGateway authorizationGateway;
	private final Messages messages;

	public AuthorizationService(AuthorizationGateway authorizationGateway, Messages messages) {
		this.authorizationGateway = authorizationGateway;
		this.messages = messages;
	}

	public boolean hasPermission(String permission, UUID organizationId) {
		Set<String> permissions = authorizationGateway.findPermissions(organizationId);
		return permissions.contains(permission);
	}

	public void requirePermission(String permission, UUID organizationId) {
		if (!hasPermission(permission, organizationId)) {
			throw new ForbiddenException(messages.get("error.forbidden"));
		}
	}
}
