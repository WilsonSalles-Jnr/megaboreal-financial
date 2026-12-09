package com.megaboreal.financial.domain.port.out;

public interface RequestMetadata {

	String correlationId();

	String clientIp();

	String originService();
}
