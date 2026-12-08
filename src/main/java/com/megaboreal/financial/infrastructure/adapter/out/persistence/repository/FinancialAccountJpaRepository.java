package com.megaboreal.financial.infrastructure.adapter.out.persistence.repository;

import com.megaboreal.financial.domain.model.AccountStatus;
import com.megaboreal.financial.infrastructure.adapter.out.persistence.entity.FinancialAccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FinancialAccountJpaRepository extends JpaRepository<FinancialAccountEntity, UUID> {

	Optional<FinancialAccountEntity> findByIdAndOrganizationId(UUID id, UUID organizationId);

	List<FinancialAccountEntity> findByOrganizationIdAndStatusOrderByNameAsc(UUID organizationId,
			AccountStatus status);

	List<FinancialAccountEntity> findByOrganizationIdAndBranchIdAndStatusOrderByNameAsc(UUID organizationId,
			UUID branchId, AccountStatus status);

	boolean existsByIdAndOrganizationId(UUID id, UUID organizationId);
}
