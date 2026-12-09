package com.megaboreal.financial.infrastructure.adapter.out.metrics;

import com.megaboreal.financial.domain.port.out.Metrics;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import org.springframework.stereotype.Component;

@Component
public class MicrometerMetricsAdapter implements Metrics {

	private final MeterRegistry meterRegistry;

	public MicrometerMetricsAdapter(MeterRegistry meterRegistry) {
		this.meterRegistry = meterRegistry;
	}

	@Override
	public void increment(String name, String... tags) {
		meterRegistry.counter(name, Tags.of(tags)).increment();
	}
}
