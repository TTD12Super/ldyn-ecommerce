package com.ldyn.audit.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminAuditRepository {
    private final JdbcTemplate jdbc;

    public AdminAuditRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public void record(UUID actor, String action, String resourceType, UUID resourceId,
            String details, String requestId, Instant occurredAt) {
        jdbc.update("INSERT INTO admin_audit_events(id,actor_user_id,action,resource_type,resource_id,details,request_id,occurred_at) VALUES(?,?,?,?,?,?::jsonb,?,?)",
                UUID.randomUUID(), actor, action, resourceType, resourceId,
                details == null ? "{}" : details, requestId == null ? "" : requestId, Timestamp.from(occurredAt));
    }
}
