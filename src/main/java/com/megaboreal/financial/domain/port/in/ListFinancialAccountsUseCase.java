package com.megaboreal.financial.domain.port.in;

import com.megaboreal.financial.domain.model.FinancialAccount;

import java.util.List;
import java.util.UUID;

public interface ListFinancialAccountsUseCase {

	List<FinancialAccount> list(UUID organizationId, UUID branchId);
}
