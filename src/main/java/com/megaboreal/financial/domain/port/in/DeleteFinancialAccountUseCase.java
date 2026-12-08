package com.megaboreal.financial.domain.port.in;

import java.util.UUID;

public interface DeleteFinancialAccountUseCase {

	void delete(UUID organizationId, UUID accountId);
}
