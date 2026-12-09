package com.megaboreal.financial;

import com.megaboreal.financial.domain.model.IdentityProfile;
import com.megaboreal.financial.domain.model.OrganizationMembership;
import com.megaboreal.financial.domain.port.out.IdentityGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class FinancialAccountsIT {

	private static final UUID ORG_A = UUID.randomUUID();
	private static final UUID ORG_B = UUID.randomUUID();

	@ServiceConnection
	@Container
	static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@MockitoBean
	IdentityGateway identityGateway;

	@BeforeEach
	void resetIdentity() {
		when(identityGateway.findCurrentIdentity()).thenReturn(Optional.empty());
	}

	private void mockMembership(UUID organizationId, Set<String> permissions) {
		IdentityProfile profile = new IdentityProfile();
		profile.setUserId(UUID.randomUUID());
		profile.setSubject("user-1");
		OrganizationMembership membership = new OrganizationMembership();
		membership.setMembershipId(UUID.randomUUID());
		membership.setOrganizationId(organizationId);
		membership.setOrganizationName("Org " + organizationId);
		membership.setStatus("ACTIVE");
		membership.setRoles(Set.of("FINANCIAL_VIEWER"));
		membership.setPermissions(permissions);
		profile.setMemberships(List.of(membership));
		when(identityGateway.findCurrentIdentity()).thenReturn(Optional.of(profile));
	}

	@Test
	void requiresAuthentication() throws Exception {
		mockMvc.perform(get("/api/organizations/{org}/accounts", ORG_A))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void deniesAccessToOrganizationWithoutMembership() throws Exception {
		mockMembership(ORG_B, Set.of("accounts:read"));
		mockMvc.perform(get("/api/organizations/{org}/accounts", ORG_A).with(jwt()))
				.andExpect(status().isForbidden());
	}

	@Test
	void deniesAccessWithoutPermission() throws Exception {
		mockMembership(ORG_A, Set.of());
		mockMvc.perform(get("/api/organizations/{org}/accounts", ORG_A).with(jwt()))
				.andExpect(status().isForbidden());
	}

	@Test
	void listsAccountsForAuthorizedMember() throws Exception {
		mockMembership(ORG_A, Set.of("accounts:read"));
		mockMvc.perform(get("/api/organizations/{org}/accounts", ORG_A).with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray());
	}

	@Test
	void rejectsMutationWithoutNonce() throws Exception {
		mockMembership(ORG_A, Set.of("accounts:write"));
		mockMvc.perform(post("/api/organizations/{org}/accounts", ORG_A)
						.with(jwt())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Caixa","type":"CASH","currency":"BRL","initialBalance":100.00}
								"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void createsAccountAndWritesAuditEntry() throws Exception {
		mockMembership(ORG_A, Set.of("accounts:write"));
		String nonce = UUID.randomUUID().toString();
		mockMvc.perform(post("/api/organizations/{org}/accounts", ORG_A)
						.with(jwt())
						.header("X-Nonce", nonce)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Caixa Principal","type":"CASH","currency":"BRL","initialBalance":250.50}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.tenantId").value(ORG_A.toString()))
				.andExpect(jsonPath("$.organizationId").value(ORG_A.toString()));

		Long auditRows = jdbcTemplate.queryForObject(
				"SELECT count(*) FROM financial.financial_audit_log "
						+ "WHERE operation='CREATE' AND resource_type='FINANCIAL_ACCOUNT'",
				Long.class);
		assertThat(auditRows).isGreaterThanOrEqualTo(1);
	}

	@Test
	void rejectsDuplicateNonce() throws Exception {
		mockMembership(ORG_A, Set.of("accounts:write"));
		String nonce = UUID.randomUUID().toString();
		String body = """
				{"name":"Caixa","type":"CASH","currency":"BRL","initialBalance":0}
				""";
		mockMvc.perform(post("/api/organizations/{org}/accounts", ORG_A)
						.with(jwt()).header("X-Nonce", nonce)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/api/organizations/{org}/accounts", ORG_A)
						.with(jwt()).header("X-Nonce", nonce)
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isConflict());
	}
}
