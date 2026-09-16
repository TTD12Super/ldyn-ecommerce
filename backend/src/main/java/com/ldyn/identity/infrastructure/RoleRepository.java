package com.ldyn.identity.infrastructure;

import com.ldyn.identity.domain.Role;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RoleRepository {
    private final JdbcTemplate jdbc;
    public RoleRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** All role mutations and bootstrap take this lock first, until transaction commit. */
    public void lockMutations() {
        jdbc.queryForObject("SELECT code FROM roles WHERE code = 'ADMIN' FOR UPDATE", String.class);
    }
    public List<Role> roles(UUID userId) {
        return jdbc.queryForList("SELECT role_code FROM user_roles WHERE user_id = ? ORDER BY role_code",
                String.class, userId).stream().map(Role::valueOf).toList();
    }
    public boolean isEffectiveAdmin(UUID userId) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM user_roles r JOIN users u ON u.id = r.user_id
                WHERE r.user_id = ? AND r.role_code = 'ADMIN' AND u.status = 'ACTIVE' AND u.email_verified = true
                """, Integer.class, userId) > 0;
    }
    public int effectiveAdmins() {
        return jdbc.queryForObject("""
                SELECT count(*) FROM user_roles r JOIN users u ON u.id = r.user_id
                WHERE r.role_code = 'ADMIN' AND u.status = 'ACTIVE' AND u.email_verified = true
                """, Integer.class);
    }
    public void assign(UUID target, Role role, UUID actor, Instant now) {
        jdbc.update("INSERT INTO user_roles(user_id,role_code,assigned_at,assigned_by) VALUES(?,?,?,?)",
                target, role.name(), Timestamp.from(now), actor);
    }
    public void revoke(UUID target, Role role) {
        jdbc.update("DELETE FROM user_roles WHERE user_id = ? AND role_code = ?", target, role.name());
    }
    public void audit(UUID actor, UUID target, Role role, String action, Instant now, String requestId) {
        jdbc.update("""
                INSERT INTO role_audit(id,actor_user_id,target_user_id,role_code,action,occurred_at,request_id)
                VALUES(?,?,?,?,?,?,?)
                """, UUID.randomUUID(), actor, target, role.name(), action, Timestamp.from(now), requestId);
    }
}
