package com.megaboreal.financial.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateFinancialAccountCommand(
		UUID branchId,
		String name,
		AccountType type,
		String bankCode,
		String agency,
		String accountNumber,
		String currency,
		BigDecimal initialBalance,
		AccountStatus status) {
}
