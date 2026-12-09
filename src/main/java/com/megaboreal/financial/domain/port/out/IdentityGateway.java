package com.megaboreal.financial.domain.port.out;

import com.megaboreal.financial.domain.model.IdentityProfile;

import java.util.Optional;

public interface IdentityGateway {

	Optional<IdentityProfile> findCurrentIdentity();
}
