package com.megaboreal.financial.domain.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class FinancialAccount {

	private UUID id;
	private UUID organizationId;
	private UUID tenantId;
	private UUID ownerUserId;
	private UUID branchId;
	private String name;
	private AccountType type;
	private String bankCode;
	private String agency;
	private String accountNumber;
	private String currency;
	private BigDecimal initialBalance;
	private AccountStatus status = AccountStatus.ACTIVE;
	private Instant createdAt;
	private Instant updatedAt;
	private Long version;

	public BigDecimal getBalance() {
		return initialBalance != null ? initialBalance : BigDecimal.ZERO;
	}
}
