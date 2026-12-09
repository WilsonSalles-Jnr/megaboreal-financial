package com.megaboreal.financial.infrastructure.adapter.out.persistence.adapter;

import com.megaboreal.financial.domain.model.AccountStatus;
import com.megaboreal.financial.domain.model.FinancialAccount;
import com.megaboreal.financial.domain.port.out.FinancialAccountRepository;
import com.megaboreal.financial.infrastructure.adapter.out.persistence.TenantRlsSupport;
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
	private final TenantRlsSupport rlsSupport;

	public FinancialAccountRepositoryAdapter(FinancialAccountJpaRepository jpaRepository,
			PersistenceMapper mapper, TenantRlsSupport rlsSupport) {
		this.jpaRepository = jpaRepository;
		this.mapper = mapper;
		this.rlsSupport = rlsSupport;
	}

	@Override
	@Transactional
	public FinancialAccount save(FinancialAccount account) {
		rlsSupport.applyCurrentContext();
		return mapper.toDomain(jpaRepository.save(mapper.toEntity(account)));
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<FinancialAccount> findByIdAndOrganizationId(UUID id, UUID organizationId) {
		rlsSupport.applyCurrentContext();
		return jpaRepository.findByIdAndOrganizationId(id, organizationId).map(mapper::toDomain);
	}

	@Override
	@Transactional(readOnly = true)
	public List<FinancialAccount> findActiveByOrganizationId(UUID organizationId) {
		rlsSupport.applyCurrentContext();
		return jpaRepository.findByOrganizationIdAndStatusOrderByNameAsc(organizationId, AccountStatus.ACTIVE)
				.stream().map(mapper::toDomain).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<FinancialAccount> findActiveByOrganizationIdAndBranchId(UUID organizationId, UUID branchId) {
		rlsSupport.applyCurrentContext();
		return jpaRepository
				.findByOrganizationIdAndBranchIdAndStatusOrderByNameAsc(organizationId, branchId, AccountStatus.ACTIVE)
				.stream().map(mapper::toDomain).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public boolean existsByIdAndOrganizationId(UUID id, UUID organizationId) {
		rlsSupport.applyCurrentContext();
		return jpaRepository.existsByIdAndOrganizationId(id, organizationId);
	}
}
