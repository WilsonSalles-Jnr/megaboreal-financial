package com.megaboreal.financial.domain.model;

import lombok.Getter;
import lombok.Setter;

import java.util.Set;
import java.util.UUID;

@Getter
@Setter
public class OrganizationMembership {

	private UUID membershipId;
	private UUID organizationId;
	private String organizationName;
	private String status;
	private Set<String> roles = Set.of();
	private Set<String> permissions = Set.of();

	public boolean isActive() {
		return status != null && "ACTIVE".equalsIgnoreCase(status);
	}
}
