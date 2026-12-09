package com.megaboreal.financial.domain.port.out;

public interface Metrics {

	void increment(String name, String... tags);
}
