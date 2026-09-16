package com.ldyn.identity.infrastructure;

import com.ldyn.identity.domain.UserStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Explicit SQL keeps transaction locking and sensitive-column selection visible. */
@Repository
public class CustomerRepository {
    public record Customer(UUID id, String email, boolean emailVerified, UserStatus status, Instant createdAt) { }
    private final JdbcTemplate jdbc;
    public CustomerRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public Optional<Customer> findByEmail(String email) {
        return jdbc.query("SELECT * FROM users WHERE email = ?", this::map, email).stream().findFirst();
    }
    public Optional<Customer> findById(UUID id) {
        return jdbc.query("SELECT * FROM users WHERE id = ?", this::map, id).stream().findFirst();
    }
    public Customer lock(UUID id) {
        return jdbc.queryForObject("SELECT * FROM users WHERE id = ? FOR UPDATE", this::map, id);
    }
    public Customer create(String email, Instant now) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO users(id,email,status,created_at,updated_at,email_verified) VALUES(?,?,'ACTIVE',?,?,false)",
                id, email, Timestamp.from(now), Timestamp.from(now));
        jdbc.update("INSERT INTO user_roles(user_id,role_code,assigned_at) VALUES(?,'USER',?)", id, Timestamp.from(now));
        return new Customer(id, email, false, UserStatus.ACTIVE, now);
    }
    public void verify(UUID id, Instant now) {
        jdbc.update("UPDATE users SET email_verified = true, updated_at = ? WHERE id = ?", Timestamp.from(now), id);
    }
    private Customer map(ResultSet rs, int row) throws SQLException {
        return new Customer(rs.getObject("id", UUID.class), rs.getString("email"), rs.getBoolean("email_verified"),
                UserStatus.valueOf(rs.getString("status")), rs.getTimestamp("created_at").toInstant());
    }
}
