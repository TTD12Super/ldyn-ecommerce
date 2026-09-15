package com.ldyn.identity.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CredentialRepository {
    private final JdbcTemplate jdbc;
    public CredentialRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public Optional<String> passwordHash(UUID userId) {
        return jdbc.queryForList("SELECT password_hash FROM user_credentials WHERE user_id = ?", String.class, userId)
                .stream().findFirst();
    }
    public void create(UUID userId, String hash, Instant now) {
        jdbc.update("INSERT INTO user_credentials(user_id,password_hash,updated_at) VALUES(?,?,?)",
                userId, hash, Timestamp.from(now));
    }
    public void changePassword(UUID userId, String hash, Instant now) {
        jdbc.update("UPDATE user_credentials SET password_hash = ?, updated_at = ? WHERE user_id = ?",
                hash, Timestamp.from(now), userId);
    }
}
