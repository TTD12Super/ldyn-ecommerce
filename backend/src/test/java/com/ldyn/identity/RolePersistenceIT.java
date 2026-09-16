package com.ldyn.identity;

import com.ldyn.identity.application.AuthFailure;
import com.ldyn.identity.application.RoleService;
import com.ldyn.identity.domain.Role;
import com.ldyn.identity.infrastructure.AdminBootstrap;
import com.ldyn.identity.infrastructure.RoleRepository;
import com.ldyn.identity.support.AuthPostgresSupport;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import static org.assertj.core.api.Assertions.*;

class RolePersistenceIT extends AuthPostgresSupport {
    @Autowired RoleService roleService;
    @Autowired RoleRepository roles;
    @Autowired DataSource dataSource;
    @Autowired ApplicationContext context;
    private UUID user(String name) {
        verifiedCustomer(name + "@example.com");
        return jdbc.queryForObject("SELECT id FROM users WHERE email = ?", UUID.class, name + "@example.com");
    }
    @Test void assignsBaselineAndPersistsIdempotentBootstrapAndRoleChanges() {
        assertThat(context.getBeansOfType(AdminBootstrap.class)).isEmpty();
        UUID admin = user("admin"), target = user("target");
        assertThat(roles.roles(target)).containsExactly(Role.USER);
        roleService.bootstrap(admin, "operator-id");
        roleService.bootstrap(admin, "repeat");
        roleService.change(admin, target, "ADMIN", true, "assign-id");
        roleService.change(admin, target, "ADMIN", true, "duplicate");
        assertThat(roles.roles(target)).containsExactly(Role.ADMIN, Role.USER);
        roleService.change(admin, target, "ADMIN", false, "revoke-id");
        roleService.change(admin, target, "ADMIN", false, "repeat-delete");
        assertThat(roles.roles(target)).containsExactly(Role.USER);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM role_audit", Integer.class)).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT request_id FROM role_audit WHERE action='ROLE_REVOKED'", String.class)).isEqualTo("revoke-id");
        assertThat(jdbc.queryForObject("SELECT actor_user_id FROM role_audit WHERE action='ROLE_ASSIGNED'", UUID.class)).isEqualTo(admin);
        assertThatThrownBy(() -> roleService.change(admin, admin, "ADMIN", false, "last"))
                .isInstanceOfSatisfying(AuthFailure.class, e -> assertThat(e.code()).isEqualTo("LAST_ADMIN_REQUIRED"));
    }
    @Test void rejectsInvalidForeignKeysDuplicateMembershipAndBlankRole() {
        UUID target = user("constraints");
        assertThatThrownBy(() -> jdbc.update("INSERT INTO user_roles(user_id,role_code,assigned_at) VALUES(?,'USER',CURRENT_TIMESTAMP)", target))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO user_roles(user_id,role_code,assigned_at) VALUES(?,'USER',CURRENT_TIMESTAMP)", UUID.randomUUID()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO user_roles(user_id,role_code,assigned_at) VALUES(?,'UNKNOWN',CURRENT_TIMESTAMP)", target))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO roles(code) VALUES(' ')")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO roles(code) VALUES('USER')")).isInstanceOf(DataIntegrityViolationException.class);
    }
    @Test void auditFailureRollsBackRoleMutation() {
        UUID admin = user("admin"), target = user("target");
        roleService.bootstrap(admin, "operator");
        assertThatThrownBy(() -> roleService.change(admin, target, "ADMIN", true, "x".repeat(129)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(roles.roles(target)).containsExactly(Role.USER);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM role_audit", Integer.class)).isEqualTo(1);
    }
    @Test @Timeout(30) void concurrentCrossRevocationsCannotRemoveAllAdmins() throws Exception {
        UUID a = user("admin-a"), b = user("admin-b");
        roleService.bootstrap(a, "operator");
        roleService.change(a, b, "ADMIN", true, "add");
        var barrier = new CyclicBarrier(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> { barrier.await(); return revoke(a, b); });
            var second = executor.submit(() -> { barrier.await(); return revoke(b, a); });
            assertThat(first.get() + second.get()).isEqualTo(1);
        }
        assertThat(roles.effectiveAdmins()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM role_audit WHERE action='ROLE_REVOKED'", Integer.class)).isEqualTo(1);
    }
    private int revoke(UUID actor, UUID target) {
        try { roleService.change(actor, target, "ADMIN", false, "concurrent"); return 1; }
        catch (AuthFailure e) { assertThat(e.code()).isIn("ACCESS_DENIED", "LAST_ADMIN_REQUIRED"); return 0; }
    }
    @Test void migrationBackfillsExistingCustomersAndRemainsRepeatable() {
        String schema = "rbac_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        var old = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("2").load();
        old.migrate();
        UUID id = UUID.randomUUID();
        try {
            jdbc.update("INSERT INTO " + schema + ".users(id,email) VALUES(?,'existing@example.com')", id);
            var current = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).load();
            current.migrate(); current.migrate();
            assertThat(current.validateWithResult().validationSuccessful).isTrue();
            assertThat(jdbc.queryForList("SELECT role_code FROM " + schema + ".user_roles WHERE user_id=?", String.class, id)).containsExactly("USER");
        } finally { jdbc.execute("DROP SCHEMA " + schema + " CASCADE"); }
    }
    @Test void suspendedAdminDoesNotCountAsRemainingEffectiveAdmin() {
        UUID a = user("admin-a"), b = user("admin-b");
        roleService.bootstrap(a, "operator");
        roleService.change(a, b, "ADMIN", true, "add");
        jdbc.update("UPDATE users SET status='SUSPENDED' WHERE id=?", b);
        assertThatThrownBy(() -> roleService.change(a, a, "ADMIN", false, "last"))
                .isInstanceOfSatisfying(AuthFailure.class, e -> assertThat(e.code()).isEqualTo("LAST_ADMIN_REQUIRED"));
    }
}
