package com.megaboreal.financial.infrastructure.adapter.in.web.dto;

import com.megaboreal.financial.domain.model.AccountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateFinancialAccountRequest(
		@NotBlank @Size(max = 120) String name,
		@NotNull AccountType type,
		UUID branchId,
		@Size(max = 20) String bankCode,
		@Size(max = 20) String agency,
		@Size(max = 40) String accountNumber,
		@NotBlank @Pattern(regexp = "^[A-Za-z]{3}$") String currency,
		@NotNull BigDecimal initialBalance) {
}
