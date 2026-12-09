package com.megaboreal.financial.infrastructure.adapter.out.authentication;

import java.util.List;
import java.util.UUID;

public record AuthenticationMeResponse(
		UUID id,
		String displayName,
		String email,
		String status,
		List<MembershipSummary> memberships) {

	public record MembershipSummary(
			UUID membershipId,
			UUID organizationId,
			String organizationName,
			String status,
			List<String> roles,
			List<String> permissions) {
	}
}
