package com.megaboreal.financial.application.service;

import com.megaboreal.financial.domain.exception.ForbiddenException;
import com.megaboreal.financial.domain.port.out.IdentityGateway;
import com.megaboreal.financial.domain.port.out.Messages;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AuthorizationService {

	private final IdentityGateway identityGateway;
	private final Messages messages;

	public AuthorizationService(IdentityGateway identityGateway, Messages messages) {
		this.identityGateway = identityGateway;
		this.messages = messages;
	}

	public boolean hasPermission(String permission, UUID organizationId) {
		return identityGateway.findCurrentIdentity()
				.flatMap(profile -> profile.membershipFor(organizationId))
				.map(membership -> membership.getPermissions().contains(permission))
				.orElse(false);
	}

	public void requirePermission(String permission, UUID organizationId) {
		if (!hasPermission(permission, organizationId)) {
			throw new ForbiddenException(messages.get("error.forbidden"));
		}
	}
}
