package com.megaboreal.financial.infrastructure.adapter.in.web.dto;

import com.megaboreal.financial.domain.model.AccountStatus;
import com.megaboreal.financial.domain.model.AccountType;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateFinancialAccountRequest(
		UUID branchId,
		@Size(max = 120) String name,
		AccountType type,
		@Size(max = 20) String bankCode,
		@Size(max = 20) String agency,
		@Size(max = 40) String accountNumber,
		@Pattern(regexp = "^[A-Za-z]{3}$") String currency,
		BigDecimal initialBalance,
		AccountStatus status) {
}
