package com.megaboreal.financial.domain.context;

import com.megaboreal.financial.domain.model.OrganizationMembership;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface OrganizationContext {

	Optional<UUID> organizationId();

	UUID requireOrganizationId();

	Optional<OrganizationMembership> membership();

	Set<String> roles();

	Set<String> permissions();

	boolean isMember();
}
