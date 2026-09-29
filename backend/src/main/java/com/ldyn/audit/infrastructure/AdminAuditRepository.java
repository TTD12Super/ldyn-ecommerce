package com.ldyn.audit.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminAuditRepository {
    public record Event(UUID id, UUID actorUserId, String action, String resourceType, UUID resourceId, String details, String requestId, Instant occurredAt) { }
    private final JdbcTemplate jdbc;
    public AdminAuditRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public void record(UUID actor, String action, String resourceType, UUID resourceId, String details, String requestId, Instant occurredAt) {
        jdbc.update("INSERT INTO admin_audit_events(id,actor_user_id,action,resource_type,resource_id,details,request_id,occurred_at) VALUES(?,?,?,?,?,?::jsonb,?,?)",
                UUID.randomUUID(), actor, action, resourceType, resourceId, details == null ? "{}" : details, requestId == null ? "" : requestId, Timestamp.from(occurredAt));
    }
    public List<Event> recent(int limit) {
        return jdbc.query("SELECT id,actor_user_id,action,resource_type,resource_id,details::text,request_id,occurred_at FROM admin_audit_events ORDER BY occurred_at DESC,id DESC LIMIT ?",
                (rs, row) -> new Event(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getString(3), rs.getString(4), rs.getObject(5, UUID.class), rs.getString(6), rs.getString(7), rs.getTimestamp(8).toInstant()), limit);
    }
}
