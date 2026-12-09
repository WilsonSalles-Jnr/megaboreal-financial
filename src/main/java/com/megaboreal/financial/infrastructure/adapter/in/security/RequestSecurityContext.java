package com.megaboreal.financial.infrastructure.adapter.in.security;

import com.megaboreal.financial.domain.context.CurrentUser;
import com.megaboreal.financial.domain.context.OrganizationContext;
import com.megaboreal.financial.domain.context.TenantContext;
import com.megaboreal.financial.domain.exception.DomainException;
import com.megaboreal.financial.domain.model.IdentityProfile;
import com.megaboreal.financial.domain.model.OrganizationMembership;
import com.megaboreal.financial.domain.port.out.IdentityGateway;
import com.megaboreal.financial.domain.port.out.Messages;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
public class RequestSecurityContext implements CurrentUser, OrganizationContext, TenantContext {

	private final IdentityGateway identityGateway;
	private final Messages messages;

	public RequestSecurityContext(IdentityGateway identityGateway, Messages messages) {
		this.identityGateway = identityGateway;
		this.messages = messages;
	}

	@Override
	public Optional<UUID> id() {
		return identity().map(IdentityProfile::getUserId);
	}

	@Override
	public Optional<String> subject() {
		return identity().map(IdentityProfile::getSubject);
	}

	@Override
	public Optional<String> displayName() {
		return identity().map(IdentityProfile::getDisplayName);
	}

	@Override
	public Optional<String> email() {
		return identity().map(IdentityProfile::getEmail);
	}

	@Override
	public Optional<UUID> organizationId() {
		return pathVariable("organizationId").map(this::parseUuid);
	}

	@Override
	public UUID requireOrganizationId() {
		return organizationId()
				.orElseThrow(() -> new DomainException(messages.get("error.context.organization.missing")));
	}

	@Override
	public Optional<OrganizationMembership> membership() {
		Optional<UUID> orgId = organizationId();
		if (orgId.isEmpty()) {
			return Optional.empty();
		}
		return identity().flatMap(profile -> profile.membershipFor(orgId.get()));
	}

	@Override
	public Set<String> roles() {
		return membership().map(OrganizationMembership::getRoles).orElse(Set.of());
	}

	@Override
	public Set<String> permissions() {
		return membership().map(OrganizationMembership::getPermissions).orElse(Set.of());
	}

	@Override
	public boolean isMember() {
		return membership().isPresent();
	}

	@Override
	public Optional<UUID> tenantId() {
		return organizationId();
	}

	@Override
	public UUID requireTenantId() {
		return tenantId()
				.orElseThrow(() -> new DomainException(messages.get("error.context.tenant.missing")));
	}

	private Optional<IdentityProfile> identity() {
		return identityGateway.findCurrentIdentity();
	}

	private Optional<String> pathVariable(String name) {
		ServletRequestAttributes attributes =
				(ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
		if (attributes == null) {
			return Optional.empty();
		}
		Object vars = attributes.getRequest().getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
		if (!(vars instanceof Map<?, ?> map)) {
			return Optional.empty();
		}
		Object value = map.get(name);
		return value instanceof String text && !text.isBlank() ? Optional.of(text) : Optional.empty();
	}

	private UUID parseUuid(String value) {
		try {
			return UUID.fromString(value);
		} catch (IllegalArgumentException ex) {
			return null;
		}
	}
}
