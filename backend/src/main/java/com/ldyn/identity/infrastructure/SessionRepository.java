package com.ldyn.identity.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SessionRepository {
    private final JdbcTemplate jdbc;
    public SessionRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public void create(String hash, UUID userId, Instant now, Instant expires) {
        jdbc.update("INSERT INTO auth_sessions(token_hash,user_id,created_at,expires_at) VALUES(?,?,?,?)",
                hash, userId, Timestamp.from(now), Timestamp.from(expires));
    }
    public Optional<UUID> authenticatedUser(String hash, Instant now) {
        return jdbc.queryForList("""
                SELECT s.user_id FROM auth_sessions s JOIN users u ON u.id = s.user_id
                WHERE s.token_hash = ? AND s.revoked_at IS NULL AND s.expires_at > ?
                  AND u.status = 'ACTIVE' AND u.email_verified = true
                """, UUID.class, hash, Timestamp.from(now)).stream().findFirst();
    }
    public void revoke(String hash, Instant now) {
        jdbc.update("UPDATE auth_sessions SET revoked_at = ? WHERE token_hash = ? AND revoked_at IS NULL",
                Timestamp.from(now), hash);
    }
    public void revokeAll(UUID userId, Instant now) {
        jdbc.update("UPDATE auth_sessions SET revoked_at = ? WHERE user_id = ? AND revoked_at IS NULL",
                Timestamp.from(now), userId);
    }
}
