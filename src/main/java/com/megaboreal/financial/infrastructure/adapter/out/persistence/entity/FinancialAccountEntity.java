package com.megaboreal.financial.infrastructure.adapter.out.persistence.entity;

import com.megaboreal.financial.domain.model.AccountStatus;
import com.megaboreal.financial.domain.model.AccountType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "financial_accounts", schema = "financial")
public class FinancialAccountEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "organization_id")
	private UUID organizationId;

	@Column(name = "tenant_id")
	private UUID tenantId;

	@Column(name = "owner_user_id")
	private UUID ownerUserId;

	@Column(name = "branch_id")
	private UUID branchId;

	@Column(nullable = false, length = 120)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private AccountType type;

	@Column(name = "bank_code", length = 20)
	private String bankCode;

	@Column(length = 20)
	private String agency;

	@Column(name = "account_number", length = 40)
	private String accountNumber;

	@Column(nullable = false, length = 3)
	private String currency;

	@Column(name = "initial_balance", nullable = false, precision = 19, scale = 4)
	private BigDecimal initialBalance;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private AccountStatus status = AccountStatus.ACTIVE;

	@Version
	@Column(nullable = false)
	private Long version;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
}
