package com.megaboreal.financial.infrastructure.adapter.out.authentication;

import java.util.List;
import java.util.UUID;

public record AuthenticationMeResponse(List<MembershipSummary> memberships) {

	public record MembershipSummary(
			UUID membershipId,
			UUID organizationId,
			String organizationName,
			String status,
			List<String> roles,
			List<String> permissions) {
	}
}
