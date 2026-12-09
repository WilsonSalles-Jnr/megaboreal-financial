package com.megaboreal.financial.application.service;

import com.megaboreal.financial.domain.context.CurrentUser;
import com.megaboreal.financial.domain.context.OrganizationContext;
import com.megaboreal.financial.domain.context.TenantContext;
import com.megaboreal.financial.domain.model.AuditActorType;
import com.megaboreal.financial.domain.model.AuditEvent;
import com.megaboreal.financial.domain.model.AuditOperation;
import com.megaboreal.financial.domain.port.out.AuditLogRepository;
import com.megaboreal.financial.domain.port.out.RequestMetadata;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuditService {

	private final AuditLogRepository auditLogRepository;
	private final CurrentUser currentUser;
	private final OrganizationContext organizationContext;
	private final TenantContext tenantContext;
	private final RequestMetadata requestMetadata;

	public AuditService(AuditLogRepository auditLogRepository, CurrentUser currentUser,
			OrganizationContext organizationContext, TenantContext tenantContext,
			RequestMetadata requestMetadata) {
		this.auditLogRepository = auditLogRepository;
		this.currentUser = currentUser;
		this.organizationContext = organizationContext;
		this.tenantContext = tenantContext;
		this.requestMetadata = requestMetadata;
	}

	public void record(AuditOperation operation, String resourceType, String resourceId,
			Object previousState, Object newState) {
		AuditEvent event = new AuditEvent();
		event.setOccurredAt(Instant.now());
		event.setActorType(resolveActorType());
		event.setActorId(resolveActorId());
		event.setOrganizationId(organizationContext.organizationId().orElse(null));
		event.setTenantId(tenantContext.tenantId().orElse(null));
		event.setOperation(operation);
		event.setResourceType(resourceType);
		event.setResourceId(resourceId);
		event.setPreviousState(previousState);
		event.setNewState(newState);
		event.setCorrelationId(requestMetadata.correlationId());
		event.setOriginService(requestMetadata.originService());
		event.setIpAddress(requestMetadata.clientIp());
		auditLogRepository.record(event);
	}

	private AuditActorType resolveActorType() {
		return currentUser.id().isPresent() || currentUser.subject().isPresent()
				? AuditActorType.USER
				: AuditActorType.SERVICE;
	}

	private String resolveActorId() {
		return currentUser.id().map(UUID::toString)
				.or(() -> currentUser.subject())
				.or(() -> Optional.ofNullable(requestMetadata.originService()))
				.orElse("unknown");
	}
}
