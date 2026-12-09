package com.megaboreal.financial.infrastructure.adapter.out.persistence.mapper;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.megaboreal.financial.domain.model.AuditEvent;
import com.megaboreal.financial.domain.model.FinancialAccount;
import com.megaboreal.financial.infrastructure.adapter.out.persistence.entity.AuditLogEntryEntity;
import com.megaboreal.financial.infrastructure.adapter.out.persistence.entity.FinancialAccountEntity;
import org.springframework.stereotype.Component;

@Component
public class PersistenceMapper {

	private final ObjectMapper objectMapper;

	public PersistenceMapper(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public FinancialAccount toDomain(FinancialAccountEntity entity) {
		if (entity == null) {
			return null;
		}
		FinancialAccount domain = new FinancialAccount();
		domain.setId(entity.getId());
		domain.setOrganizationId(entity.getOrganizationId());
		domain.setTenantId(entity.getTenantId());
		domain.setOwnerUserId(entity.getOwnerUserId());
		domain.setBranchId(entity.getBranchId());
		domain.setName(entity.getName());
		domain.setType(entity.getType());
		domain.setBankCode(entity.getBankCode());
		domain.setAgency(entity.getAgency());
		domain.setAccountNumber(entity.getAccountNumber());
		domain.setCurrency(entity.getCurrency());
		domain.setInitialBalance(entity.getInitialBalance());
		domain.setStatus(entity.getStatus());
		domain.setCreatedAt(entity.getCreatedAt());
		domain.setUpdatedAt(entity.getUpdatedAt());
		domain.setVersion(entity.getVersion());
		return domain;
	}

	public FinancialAccountEntity toEntity(FinancialAccount domain) {
		if (domain == null) {
			return null;
		}
		FinancialAccountEntity entity = new FinancialAccountEntity();
		entity.setId(domain.getId());
		entity.setOrganizationId(domain.getOrganizationId());
		entity.setTenantId(domain.getTenantId());
		entity.setOwnerUserId(domain.getOwnerUserId());
		entity.setBranchId(domain.getBranchId());
		entity.setName(domain.getName());
		entity.setType(domain.getType());
		entity.setBankCode(domain.getBankCode());
		entity.setAgency(domain.getAgency());
		entity.setAccountNumber(domain.getAccountNumber());
		entity.setCurrency(domain.getCurrency());
		entity.setInitialBalance(domain.getInitialBalance());
		entity.setStatus(domain.getStatus());
		entity.setVersion(domain.getVersion());
		return entity;
	}

	public AuditLogEntryEntity toAuditEntity(AuditEvent event) {
		if (event == null) {
			return null;
		}
		AuditLogEntryEntity entity = new AuditLogEntryEntity();
		entity.setId(event.getId());
		entity.setOccurredAt(event.getOccurredAt());
		entity.setActorType(event.getActorType());
		entity.setActorId(event.getActorId());
		entity.setOrganizationId(event.getOrganizationId());
		entity.setTenantId(event.getTenantId());
		entity.setBranchId(event.getBranchId());
		entity.setOperation(event.getOperation());
		entity.setResourceType(event.getResourceType());
		entity.setResourceId(event.getResourceId());
		entity.setPreviousState(toJson(event.getPreviousState()));
		entity.setNewState(toJson(event.getNewState()));
		entity.setCorrelationId(event.getCorrelationId());
		entity.setOriginService(event.getOriginService());
		entity.setIpAddress(event.getIpAddress());
		return entity;
	}

	private String toJson(Object value) {
		if (value == null) {
			return null;
		}
		if (value instanceof String text) {
			return text;
		}
		try {
			return objectMapper.writeValueAsString(value);
		} catch (JacksonException ex) {
			throw new IllegalStateException("Failed to serialize audit state", ex);
		}
	}
}
