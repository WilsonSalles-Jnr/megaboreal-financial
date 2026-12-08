package com.megaboreal.financial.domain.port.out;

import java.util.Set;
import java.util.UUID;

public interface AuthorizationGateway {

	Set<String> findPermissions(UUID organizationId);
}
