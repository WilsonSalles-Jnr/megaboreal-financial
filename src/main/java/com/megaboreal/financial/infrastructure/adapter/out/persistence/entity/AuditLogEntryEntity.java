package com.megaboreal.financial.infrastructure.adapter.out.persistence.entity;

import com.megaboreal.financial.domain.model.AuditActorType;
import com.megaboreal.financial.domain.model.AuditOperation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "financial_audit_log", schema = "financial")
public class AuditLogEntryEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@CreationTimestamp
	@Column(name = "occurred_at", nullable = false, updatable = false)
	private Instant occurredAt;

	@Enumerated(EnumType.STRING)
	@Column(name = "actor_type", nullable = false, length = 20)
	private AuditActorType actorType;

	@Column(name = "actor_id", nullable = false, length = 100)
	private String actorId;

	@Column(name = "organization_id")
	private UUID organizationId;

	@Column(name = "tenant_id")
	private UUID tenantId;

	@Column(name = "branch_id")
	private UUID branchId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private AuditOperation operation;

	@Column(name = "resource_type", nullable = false, length = 100)
	private String resourceType;

	@Column(name = "resource_id", length = 100)
	private String resourceId;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "previous_state", columnDefinition = "jsonb")
	private String previousState;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "new_state", columnDefinition = "jsonb")
	private String newState;

	@Column(name = "correlation_id", length = 100)
	private String correlationId;

	@Column(name = "origin_service", length = 100)
	private String originService;

	@Column(name = "ip_address", length = 45)
	private String ipAddress;
}
