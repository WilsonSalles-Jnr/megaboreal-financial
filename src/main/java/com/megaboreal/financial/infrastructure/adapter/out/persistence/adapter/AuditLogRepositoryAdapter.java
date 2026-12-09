package com.megaboreal.financial.infrastructure.adapter.out.persistence.adapter;

import com.megaboreal.financial.domain.model.AuditEvent;
import com.megaboreal.financial.domain.port.out.AuditLogRepository;
import com.megaboreal.financial.infrastructure.adapter.out.persistence.TenantRlsSupport;
import com.megaboreal.financial.infrastructure.adapter.out.persistence.mapper.PersistenceMapper;
import com.megaboreal.financial.infrastructure.adapter.out.persistence.repository.AuditLogJpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AuditLogRepositoryAdapter implements AuditLogRepository {

	private final AuditLogJpaRepository jpaRepository;
	private final PersistenceMapper mapper;
	private final TenantRlsSupport rlsSupport;

	public AuditLogRepositoryAdapter(AuditLogJpaRepository jpaRepository,
			PersistenceMapper mapper, TenantRlsSupport rlsSupport) {
		this.jpaRepository = jpaRepository;
		this.mapper = mapper;
		this.rlsSupport = rlsSupport;
	}

	@Override
	@Transactional
	public void record(AuditEvent event) {
		rlsSupport.applyCurrentContext();
		jpaRepository.save(mapper.toAuditEntity(event));
	}
}
