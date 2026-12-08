package com.megaboreal.financial.infrastructure.adapter.out.persistence.mapper;

import com.megaboreal.financial.domain.model.FinancialAccount;
import com.megaboreal.financial.infrastructure.adapter.out.persistence.entity.FinancialAccountEntity;
import org.springframework.stereotype.Component;

@Component
public class PersistenceMapper {

	public FinancialAccount toDomain(FinancialAccountEntity entity) {
		if (entity == null) {
			return null;
		}
		FinancialAccount domain = new FinancialAccount();
		domain.setId(entity.getId());
		domain.setOrganizationId(entity.getOrganizationId());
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
}
