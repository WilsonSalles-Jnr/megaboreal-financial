package com.megaboreal.financial.infrastructure.adapter.in.web.dto;

import com.megaboreal.financial.domain.model.AccountStatus;
import com.megaboreal.financial.domain.model.AccountType;
import com.megaboreal.financial.domain.model.FinancialAccount;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record FinancialAccountResponse(
		UUID id,
		UUID organizationId,
		UUID tenantId,
		UUID ownerUserId,
		UUID branchId,
		String name,
		AccountType type,
		String bankCode,
		String agency,
		String accountNumber,
		String currency,
		BigDecimal initialBalance,
		BigDecimal balance,
		AccountStatus status,
		Instant createdAt,
		Instant updatedAt) {

	public static FinancialAccountResponse of(FinancialAccount account) {
		return new FinancialAccountResponse(
				account.getId(),
				account.getOrganizationId(),
				account.getTenantId(),
				account.getOwnerUserId(),
				account.getBranchId(),
				account.getName(),
				account.getType(),
				account.getBankCode(),
				account.getAgency(),
				account.getAccountNumber(),
				account.getCurrency(),
				account.getInitialBalance(),
				account.getBalance(),
				account.getStatus(),
				account.getCreatedAt(),
				account.getUpdatedAt());
	}
}
