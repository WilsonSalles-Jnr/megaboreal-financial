package com.megaboreal.financial.domain.model;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class AuditEvent {

	private UUID id;
	private Instant occurredAt;
	private AuditActorType actorType;
	private String actorId;
	private UUID organizationId;
	private UUID tenantId;
	private UUID branchId;
	private AuditOperation operation;
	private String resourceType;
	private String resourceId;
	private Object previousState;
	private Object newState;
	private String correlationId;
	private String originService;
	private String ipAddress;
}
