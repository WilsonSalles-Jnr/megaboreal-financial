package com.megaboreal.financial.domain.port.out;

import com.megaboreal.financial.domain.model.FinancialAccount;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FinancialAccountRepository {

	FinancialAccount save(FinancialAccount account);

	Optional<FinancialAccount> findByIdAndOrganizationId(UUID id, UUID organizationId);

	List<FinancialAccount> findActiveByOrganizationId(UUID organizationId);

	List<FinancialAccount> findActiveByOrganizationIdAndBranchId(UUID organizationId, UUID branchId);

	boolean existsByIdAndOrganizationId(UUID id, UUID organizationId);
}
