package com.melodia.admin;

import org.springframework.data.repository.Repository;

/** Only saving is offered. There is no way to edit or delete a record from the code. */
public interface AuditLogRepository extends Repository<AuditLog, Long> {

    AuditLog save(AuditLog entry);
}
