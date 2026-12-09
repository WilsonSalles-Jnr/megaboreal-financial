package com.megaboreal.financial.infrastructure.adapter.out.persistence.repository;

import com.megaboreal.financial.infrastructure.adapter.out.persistence.entity.AuditLogEntryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditLogJpaRepository extends JpaRepository<AuditLogEntryEntity, UUID> {
}
