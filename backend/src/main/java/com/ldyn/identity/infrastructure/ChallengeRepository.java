package com.ldyn.identity.infrastructure;

import com.ldyn.identity.domain.ChallengePurpose;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ChallengeRepository {
    private final JdbcTemplate jdbc;
    public ChallengeRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public void create(String hash, UUID userId, ChallengePurpose purpose, Instant now, Instant expires) {
        jdbc.update("INSERT INTO auth_challenges(token_hash,user_id,purpose,created_at,expires_at) VALUES(?,?,?,?,?)",
                hash, userId, purpose.name(), Timestamp.from(now), Timestamp.from(expires));
    }
    public Optional<UUID> activeUser(String hash, ChallengePurpose purpose, Instant now) {
        return jdbc.queryForList("""
                SELECT user_id FROM auth_challenges WHERE token_hash = ? AND purpose = ?
                AND consumed_at IS NULL AND expires_at > ?
                """, UUID.class, hash, purpose.name(), Timestamp.from(now)).stream().findFirst();
    }
    public void consumeAll(UUID userId, ChallengePurpose purpose, Instant now) {
        jdbc.update("UPDATE auth_challenges SET consumed_at = ? WHERE user_id = ? AND purpose = ? AND consumed_at IS NULL",
                Timestamp.from(now), userId, purpose.name());
    }
}
