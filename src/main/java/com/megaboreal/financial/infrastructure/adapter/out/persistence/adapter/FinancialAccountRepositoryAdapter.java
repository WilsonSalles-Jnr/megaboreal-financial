package com.megaboreal.financial.infrastructure.adapter.out.persistence.adapter;

import com.megaboreal.financial.domain.model.AccountStatus;
import com.megaboreal.financial.domain.model.FinancialAccount;
import com.megaboreal.financial.domain.port.out.FinancialAccountRepository;
import com.megaboreal.financial.infrastructure.adapter.out.persistence.mapper.PersistenceMapper;
import com.megaboreal.financial.infrastructure.adapter.out.persistence.repository.FinancialAccountJpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class FinancialAccountRepositoryAdapter implements FinancialAccountRepository {

	private final FinancialAccountJpaRepository jpaRepository;
	private final PersistenceMapper mapper;

	public FinancialAccountRepositoryAdapter(FinancialAccountJpaRepository jpaRepository,
			PersistenceMapper mapper) {
		this.jpaRepository = jpaRepository;
		this.mapper = mapper;
	}

	@Override
	@Transactional
	public FinancialAccount save(FinancialAccount account) {
		return mapper.toDomain(jpaRepository.save(mapper.toEntity(account)));
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<FinancialAccount> findByIdAndOrganizationId(UUID id, UUID organizationId) {
		return jpaRepository.findByIdAndOrganizationId(id, organizationId).map(mapper::toDomain);
	}

	@Override
	@Transactional(readOnly = true)
	public List<FinancialAccount> findActiveByOrganizationId(UUID organizationId) {
		return jpaRepository.findByOrganizationIdAndStatusOrderByNameAsc(organizationId, AccountStatus.ACTIVE)
				.stream().map(mapper::toDomain).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<FinancialAccount> findActiveByOrganizationIdAndBranchId(UUID organizationId, UUID branchId) {
		return jpaRepository
				.findByOrganizationIdAndBranchIdAndStatusOrderByNameAsc(organizationId, branchId, AccountStatus.ACTIVE)
				.stream().map(mapper::toDomain).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public boolean existsByIdAndOrganizationId(UUID id, UUID organizationId) {
		return jpaRepository.existsByIdAndOrganizationId(id, organizationId);
	}
}
