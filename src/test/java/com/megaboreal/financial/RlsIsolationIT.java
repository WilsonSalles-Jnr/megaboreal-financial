package com.megaboreal.financial;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class RlsIsolationIT {

	private static final String APP_ROLE = "financial_app_test";
	private static final String NIL_UUID = "00000000-0000-0000-0000-000000000000";

	@ServiceConnection
	@Container
	static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Test
	void rlsIsolatesRowsBetweenTenantsForNonPrivilegedRole() throws Exception {
		UUID orgA = UUID.randomUUID();
		UUID orgB = UUID.randomUUID();
		UUID accountA = UUID.randomUUID();
		UUID accountB = UUID.randomUUID();

		insertAccount(accountA, orgA);
		insertAccount(accountB, orgB);
		createAppRole();

		try (Connection connection = DriverManager.getConnection(
				postgres.getJdbcUrl(), APP_ROLE, "test")) {
			connection.setAutoCommit(false);
			try (Statement statement = connection.createStatement()) {
				statement.execute("SET LOCAL app.tenant_id = '" + orgA + "'");
				statement.execute("SET LOCAL app.organization_id = '" + orgA + "'");
				statement.execute("SET LOCAL app.user_id = '" + NIL_UUID + "'");

				ResultSet result = statement.executeQuery(
						"SELECT count(*) FROM financial.financial_accounts");
				result.next();
				assertThat(result.getInt(1)).isEqualTo(1);

				assertThatThrownBy(() -> statement.executeUpdate(
						"INSERT INTO financial.financial_accounts "
								+ "(id, organization_id, tenant_id, name, type, currency, "
								+ "initial_balance, status, version, created_at, updated_at) "
								+ "VALUES ('" + UUID.randomUUID() + "', '" + orgB + "', '" + orgB
								+ "', 'Cross', 'CASH', 'BRL', 0, 'ACTIVE', 0, now(), now())"))
						.isInstanceOf(SQLException.class);
			}
			connection.rollback();
		}
	}

	@Test
	void rlsFailsClosedWhenTenantContextIsMissing() throws Exception {
		createAppRole();
		try (Connection connection = DriverManager.getConnection(
				postgres.getJdbcUrl(), APP_ROLE, "test")) {
			connection.setAutoCommit(false);
			try (Statement statement = connection.createStatement()) {
				ResultSet result = statement.executeQuery(
						"SELECT count(*) FROM financial.financial_accounts");
				result.next();
				assertThat(result.getInt(1)).isZero();
			}
			connection.rollback();
		}
	}

	@Test
	void auditLogRejectsUpdatesAndDeletes() {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update(
				"INSERT INTO financial.financial_audit_log "
						+ "(id, occurred_at, actor_type, actor_id, operation, resource_type) "
						+ "VALUES (?, now(), 'USER', 'tester', 'OTHER', 'TEST')",
				id);
		assertThatThrownBy(() -> jdbcTemplate.update(
				"UPDATE financial.financial_audit_log SET actor_id='x' WHERE id=?", id))
				.hasMessageContaining("immutable");
		assertThatThrownBy(() -> jdbcTemplate.update(
				"DELETE FROM financial.financial_audit_log WHERE id=?", id))
				.hasMessageContaining("immutable");
	}

	@Test
	void ownershipConstraintRejectsRecordWithoutTenant() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO financial.financial_accounts "
						+ "(id, organization_id, tenant_id, name, type, currency, "
						+ "initial_balance, status, version, created_at, updated_at) "
						+ "VALUES (?, ?, NULL, 'NoTenant', 'CASH', 'BRL', 0, 'ACTIVE', 0, now(), now())",
				UUID.randomUUID(), UUID.randomUUID()))
				.isInstanceOf(Exception.class);
	}

	private void insertAccount(UUID id, UUID organizationId) {
		jdbcTemplate.update(
				"INSERT INTO financial.financial_accounts "
						+ "(id, organization_id, tenant_id, name, type, currency, "
						+ "initial_balance, status, version, created_at, updated_at) "
						+ "VALUES (?, ?, ?, 'Account', 'CASH', 'BRL', 0, 'ACTIVE', 0, now(), now())",
				id, organizationId, organizationId);
	}

	private void createAppRole() {
		jdbcTemplate.execute(
				"DO $$ BEGIN IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname='"
						+ APP_ROLE + "') THEN CREATE ROLE " + APP_ROLE
						+ " LOGIN PASSWORD 'test' NOBYPASSRLS; END IF; END $$;");
		jdbcTemplate.execute("GRANT USAGE ON SCHEMA financial TO " + APP_ROLE);
		jdbcTemplate.execute("GRANT SELECT, INSERT, UPDATE, DELETE "
				+ "ON financial.financial_accounts TO " + APP_ROLE);
		jdbcTemplate.execute("GRANT SELECT, INSERT "
				+ "ON financial.financial_audit_log TO " + APP_ROLE);
	}
}
