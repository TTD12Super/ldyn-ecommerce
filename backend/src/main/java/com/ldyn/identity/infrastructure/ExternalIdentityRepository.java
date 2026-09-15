package com.ldyn.identity.infrastructure;

import com.ldyn.identity.domain.ExternalIdentityKey;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ExternalIdentityRepository {
    private final JdbcTemplate jdbc;
    public ExternalIdentityRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public Optional<UUID> owner(ExternalIdentityKey key) {
        return jdbc.queryForList("SELECT user_id FROM external_identities WHERE provider = ? AND provider_subject = ?",
                UUID.class, key.provider().name(), key.subject()).stream().findFirst();
    }
    /** Internal persistence only. No HTTP endpoint writes provider identities. */
    public void insert(UUID userId, ExternalIdentityKey key, Instant now) {
        jdbc.update("INSERT INTO external_identities(id,user_id,provider,provider_subject,created_at) VALUES(?,?,?,?,?)",
                UUID.randomUUID(), userId, key.provider().name(), key.subject(), Timestamp.from(now));
    }
}
