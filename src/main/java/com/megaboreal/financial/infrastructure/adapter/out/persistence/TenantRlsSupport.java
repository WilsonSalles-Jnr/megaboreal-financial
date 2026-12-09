package com.megaboreal.financial.infrastructure.adapter.out.persistence;

import com.megaboreal.financial.domain.context.CurrentUser;
import com.megaboreal.financial.domain.context.OrganizationContext;
import com.megaboreal.financial.domain.context.TenantContext;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.PreparedStatement;
import java.util.UUID;

@Component
public class TenantRlsSupport {

	private static final String NIL_UUID = "00000000-0000-0000-0000-000000000000";
	private static final String APPLY_CONTEXT_SQL =
			"SELECT set_config('app.tenant_id', ?, true), "
					+ "set_config('app.organization_id', ?, true), "
					+ "set_config('app.user_id', ?, true)";

	private final EntityManager entityManager;
	private final TenantContext tenantContext;
	private final OrganizationContext organizationContext;
	private final CurrentUser currentUser;

	public TenantRlsSupport(EntityManager entityManager, TenantContext tenantContext,
			OrganizationContext organizationContext, CurrentUser currentUser) {
		this.entityManager = entityManager;
		this.tenantContext = tenantContext;
		this.organizationContext = organizationContext;
		this.currentUser = currentUser;
	}

	/**
	 * Establishes the transaction-local RLS context (SET LOCAL equivalent via
	 * {@code set_config(..., true)}) on the current JDBC connection. Must be
	 * invoked inside an active transaction, before any protected query.
	 * No-op outside a transaction.
	 */
	public void applyCurrentContext() {
		if (!TransactionSynchronizationManager.isActualTransactionActive()) {
			return;
		}
		String tenantId = orNil(tenantContext.tenantId());
		String organizationId = orNil(organizationContext.organizationId());
		String userId = orNil(currentUser.id());
		entityManager.unwrap(Session.class).doWork(connection -> {
			try (PreparedStatement statement = connection.prepareStatement(APPLY_CONTEXT_SQL)) {
				statement.setString(1, tenantId);
				statement.setString(2, organizationId);
				statement.setString(3, userId);
				statement.execute();
			}
		});
	}

	private String orNil(java.util.Optional<UUID> value) {
		return value.map(UUID::toString).orElse(NIL_UUID);
	}
}
