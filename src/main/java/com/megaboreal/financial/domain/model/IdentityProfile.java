package com.megaboreal.financial.domain.model;

import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Getter
@Setter
public class IdentityProfile {

	private UUID userId;
	private String subject;
	private String displayName;
	private String email;
	private String status;
	private List<OrganizationMembership> memberships = List.of();

	public Optional<OrganizationMembership> membershipFor(UUID organizationId) {
		if (organizationId == null) {
			return Optional.empty();
		}
		return memberships.stream()
				.filter(membership -> organizationId.equals(membership.getOrganizationId()))
				.filter(OrganizationMembership::isActive)
				.findFirst();
	}
}
