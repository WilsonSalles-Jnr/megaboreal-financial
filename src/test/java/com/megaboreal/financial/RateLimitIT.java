package com.megaboreal.financial;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
@org.springframework.test.context.TestPropertySource(
		properties = "app.security.rate-limit.max-requests=3")
class RateLimitIT {

	@ServiceConnection
	@Container
	static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

	@Autowired
	MockMvc mockMvc;

	@Test
	void rejectsRequestsBeyondLimitWith429() throws Exception {
		for (int i = 0; i < 3; i++) {
			mockMvc.perform(get("/api/organizations/{org}/accounts",
						java.util.UUID.randomUUID()))
					.andExpect(status().isUnauthorized());
		}
		mockMvc.perform(get("/api/organizations/{org}/accounts",
					java.util.UUID.randomUUID()))
				.andExpect(status().isTooManyRequests());
	}
}
