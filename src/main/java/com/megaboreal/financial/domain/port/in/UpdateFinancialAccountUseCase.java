package com.megaboreal.financial.domain.port.in;

import com.megaboreal.financial.domain.model.FinancialAccount;
import com.megaboreal.financial.domain.model.UpdateFinancialAccountCommand;

import java.util.UUID;

public interface UpdateFinancialAccountUseCase {

	FinancialAccount update(UUID organizationId, UUID accountId, UpdateFinancialAccountCommand command);
}
