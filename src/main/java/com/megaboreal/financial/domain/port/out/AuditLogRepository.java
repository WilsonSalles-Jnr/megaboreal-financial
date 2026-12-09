package com.megaboreal.financial.domain.port.out;

import com.megaboreal.financial.domain.model.AuditEvent;

public interface AuditLogRepository {

	void record(AuditEvent event);
}
