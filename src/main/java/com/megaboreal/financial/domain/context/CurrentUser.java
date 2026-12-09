package com.megaboreal.financial.domain.context;

import java.util.Optional;
import java.util.UUID;

public interface CurrentUser {

	Optional<UUID> id();

	Optional<String> subject();

	Optional<String> displayName();

	Optional<String> email();
}
