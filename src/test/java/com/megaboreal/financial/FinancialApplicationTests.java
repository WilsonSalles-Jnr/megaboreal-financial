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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class FinancialApplicationTests {

	@ServiceConnection
	@Container
	static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Test
	void contextLoads() {
	}

	@Test
	void liquibaseMigrationsAreApplied() {
		assertThat(jdbcTemplate.queryForObject(
				"SELECT count(*) FROM databasechangelog", Long.class)).isGreaterThanOrEqualTo(6);
	}

	@Test
	void financialTablesExistWithOwnershipColumns() {
		for (String table : new String[]{"financial_accounts", "financial_audit_log"}) {
			Long count = jdbcTemplate.queryForObject(
					"SELECT count(*) FROM information_schema.tables "
							+ "WHERE table_schema='financial' AND table_name=?",
					Long.class, table);
			assertThat(count).isEqualTo(1L);
		}
		Long ownershipColumns = jdbcTemplate.queryForObject(
				"SELECT count(*) FROM information_schema.columns "
						+ "WHERE table_schema='financial' AND table_name='financial_accounts' "
						+ "AND column_name IN ('tenant_id','owner_user_id')",
				Long.class);
		assertThat(ownershipColumns).isEqualTo(2L);
	}

	@Test
	void rlsIsEnabledAndForcedOnFinancialTables() {
		Long protectedTables = jdbcTemplate.queryForObject(
				"SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace "
						+ "WHERE n.nspname='financial' AND c.relname IN ('financial_accounts','financial_audit_log') "
						+ "AND c.relrowsecurity AND c.relforcerowsecurity",
				Long.class);
		assertThat(protectedTables).isEqualTo(2L);
	}

	@Test
	void auditLogRejectsMutation() {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update(
				"INSERT INTO financial.financial_audit_log "
						+ "(id, occurred_at, actor_type, actor_id, organization_id, tenant_id, "
						+ "operation, resource_type, resource_id) "
						+ "VALUES (?, now(), 'USER', 'test-user', ?, ?, 'OTHER', 'TEST', '1')",
				id, UUID.randomUUID(), UUID.randomUUID());
		org.assertj.core.api.Assertions.assertThatThrownBy(() ->
				jdbcTemplate.update("UPDATE financial.financial_audit_log SET actor_id='x' WHERE id=?", id))
				.hasMessageContaining("immutable");
	}
}
