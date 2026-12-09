package com.megaboreal.financial.domain.context;

import java.util.Optional;
import java.util.UUID;

public interface TenantContext {

	Optional<UUID> tenantId();

	UUID requireTenantId();
}
