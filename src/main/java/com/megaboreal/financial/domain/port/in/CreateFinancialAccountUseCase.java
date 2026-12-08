package com.megaboreal.financial.domain.port.in;

import com.megaboreal.financial.domain.model.CreateFinancialAccountCommand;
import com.megaboreal.financial.domain.model.FinancialAccount;

import java.util.UUID;

public interface CreateFinancialAccountUseCase {

	FinancialAccount create(UUID organizationId, CreateFinancialAccountCommand command);
}
