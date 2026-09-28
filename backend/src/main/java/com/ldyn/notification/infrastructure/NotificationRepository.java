package com.ldyn.notification.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class NotificationRepository {
    public record OutboxEvent(UUID id, String eventType, String payload) { }
    public record Notification(UUID id, UUID sourceEventId, String eventType, String notificationType, String recipient,
            String channel, String locale, String templateKey, String templateVersion, String status, int attempts,
            String providerMessageId, String lastError, String subject, String body) { }
    private final JdbcTemplate jdbc;
    public NotificationRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<OutboxEvent> unhandledEvents(int limit) {
        return jdbc.query("SELECT e.id,e.event_type,e.payload::text FROM outbox_events e WHERE e.event_type IN ('OrderCreated','ShipmentRequested') AND NOT EXISTS (SELECT 1 FROM notifications n WHERE n.source_event_id=e.id) ORDER BY e.occurred_at,e.id LIMIT ?",
                (rs, row) -> new OutboxEvent(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3)), limit);
    }

    public boolean request(UUID eventId, String eventType, String type, String recipient, String channel, String locale,
            String template, String version, String subject, String body, Instant now) {
        return jdbc.update("INSERT INTO notifications(id,source_event_id,event_type,notification_type,recipient,channel,locale,template_key,template_version,status,subject,body,created_at,updated_at) VALUES(?,?,?,?,?,?,?,?,?,'PENDING',?,?,?,?) ON CONFLICT(source_event_id,channel,recipient,template_key,locale) DO NOTHING",
                UUID.randomUUID(), eventId, eventType, type, recipient, channel, locale, template, version, subject, body, ts(now), ts(now)) == 1;
    }

    public List<Notification> pending(int limit) {
        return jdbc.query("SELECT id,source_event_id,event_type,notification_type,recipient,channel,locale,template_key,template_version,status,attempts,provider_message_id,last_error,subject,body FROM notifications WHERE status IN ('PENDING','FAILED') AND attempts < 5 ORDER BY updated_at,id LIMIT ? FOR UPDATE SKIP LOCKED", this::map, limit);
    }
    public List<Notification> list() { return jdbc.query("SELECT id,source_event_id,event_type,notification_type,recipient,channel,locale,template_key,template_version,status,attempts,provider_message_id,last_error,subject,body FROM notifications ORDER BY created_at DESC,id DESC LIMIT 100", this::map); }
    public void markSent(UUID id, String providerId, Instant now) { jdbc.update("UPDATE notifications SET status='SENT',provider_message_id=?,last_error=NULL,attempts=attempts+1,updated_at=?,sent_at=? WHERE id=?", providerId, ts(now), ts(now), id); }
    public void markFailed(UUID id, String error, Instant now) { jdbc.update("UPDATE notifications SET status='FAILED',last_error=?,attempts=attempts+1,updated_at=? WHERE id=?", truncate(error), ts(now), id); }
    public void retry(UUID id) { jdbc.update("UPDATE notifications SET status='PENDING',last_error=NULL,updated_at=clock_timestamp() WHERE id=? AND status='FAILED'", id); }
    private Notification map(java.sql.ResultSet rs, int row) throws java.sql.SQLException { return new Notification(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9), rs.getString(10), rs.getInt(11), rs.getString(12), rs.getString(13), rs.getString(14), rs.getString(15)); }
    private static Timestamp ts(Instant value) { return Timestamp.from(value); }
    private static String truncate(String value) { return value == null ? "NOTIFICATION_DELIVERY_FAILED" : value.substring(0, Math.min(500, value.length())); }
}
