package com.ldyn.identity;

import com.ldyn.identity.application.RoleService;
import com.ldyn.identity.support.AuthPostgresSupport;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import static org.assertj.core.api.Assertions.assertThat;

/** Real frontend + backend + PostgreSQL; no mocked routes or security bypasses. */
class AdminBrowserE2E extends AuthPostgresSupport {
    @LocalServerPort int port;
    @Autowired RoleService roles;
    @Test @Timeout(90) void userDeniedAdminAllowedAndRealRoleMutationWorks() throws Exception {
        verifiedCustomer("admin-browser@example.com");
        verifiedCustomer("user-browser@example.com");
        UUID admin = jdbc.queryForObject("SELECT id FROM users WHERE email='admin-browser@example.com'", UUID.class);
        roles.bootstrap(admin, "e2e-controlled-bootstrap");
        String node = System.getenv().getOrDefault("LDYN_NODE_BIN", "node");
        Path script = Path.of("..", "e2e", "admin-browser-smoke.mjs").toAbsolutePath();
        Path log = Path.of("target", "admin-browser.log");
        Process process = new ProcessBuilder(node, script.toString(), "http://localhost:" + port)
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertThat(process.waitFor(75, TimeUnit.SECONDS)).isTrue();
            assertThat(process.exitValue()).as("Browser output: %s", Files.readString(log)).isZero();
            assertThat(Files.readString(log)).contains("PASS: admin browser authorization");
        } finally { process.destroyForcibly(); }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM role_audit WHERE action='ROLE_ASSIGNED'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM role_audit WHERE action='ROLE_REVOKED'", Integer.class)).isEqualTo(1);
    }
}
