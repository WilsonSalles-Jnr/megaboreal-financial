package com.megaboreal.financial.domain.port.in;

import com.megaboreal.financial.domain.model.FinancialAccount;

import java.util.UUID;

public interface GetFinancialAccountUseCase {

	FinancialAccount get(UUID organizationId, UUID accountId);
}
