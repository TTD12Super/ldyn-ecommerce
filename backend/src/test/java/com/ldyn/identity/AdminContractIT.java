package com.ldyn.identity;

import com.ldyn.identity.application.RoleService;
import com.ldyn.identity.support.AuthPostgresSupport;
import com.ldyn.identity.support.MockBrowser;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

class AdminContractIT extends AuthPostgresSupport {
    @Autowired RoleService roles;
    private MockBrowser browser() { return new MockBrowser(mvc, mapper); }
    private UUID user(String email) {
        verifiedCustomer(email);
        return jdbc.queryForObject("SELECT id FROM users WHERE email=?", UUID.class, email);
    }
    private void error(MockHttpServletResponse response, int status, String code) throws Exception {
        assertThat(response.getStatus()).isEqualTo(status);
        var json = mapper.readTree(response.getContentAsString());
        assertThat(json.properties()).extracting(Map.Entry::getKey).containsExactlyInAnyOrder("code", "message", "requestId", "fieldErrors");
        assertThat(json.get("code").asText()).isEqualTo(code);
        assertThat(json.get("requestId").asText()).isEqualTo("auth-contract-test");
        assertThat(response.getContentAsString()).doesNotContain("password_hash", "token_hash", "SELECT ", "stackTrace");
    }
    @Test void anonymousAndUserAreDeniedAcrossAllAdminRoutes() throws Exception {
        UUID id = user("user@example.com");
        var client = browser();
        for (int expected : new int[]{401, 403}) {
            String code = expected == 401 ? "AUTHENTICATION_REQUIRED" : "ACCESS_DENIED";
            error(client.getPath("/api/v1/admin/me"), expected, code);
            error(client.getPath("/api/v1/admin/users/" + id + "/roles"), expected, code);
            error(client.postJson("/api/v1/admin/users/" + id + "/roles/ADMIN", Map.of()), expected, code);
            error(client.deletePath("/api/v1/admin/users/" + id + "/roles/ADMIN"), expected, code);
            client.postJson("/api/v1/auth/login", loginBody("user@example.com"));
        }
    }
    @Test void adminCanManageRolesAndChangesApplyToExistingSessions() throws Exception {
        UUID admin = user("admin@example.com"), target = user("target@example.com");
        roles.bootstrap(admin, "operator");
        var client = browser(); var targetClient = browser();
        assertThat(client.postJson("/api/v1/auth/login", loginBody("admin@example.com")).getStatus()).isEqualTo(200);
        targetClient.postJson("/api/v1/auth/login", loginBody("target@example.com"));
        var me = client.getPath("/api/v1/admin/me");
        assertThat(me.getStatus()).isEqualTo(200);
        assertThat(client.json(me).properties()).extracting(Map.Entry::getKey).containsExactlyInAnyOrder("id", "email", "roles");
        assertThat(client.json(me).get("roles").toString()).isEqualTo("[\"ADMIN\",\"USER\"]");
        String path = "/api/v1/admin/users/" + target + "/roles";
        assertThat(client.getPath(path).getStatus()).isEqualTo(200);
        assertThat(client.json(client.getPath(path)).properties()).extracting(Map.Entry::getKey).containsExactlyInAnyOrder("userId", "roles");
        error(targetClient.getPath("/api/v1/admin/me"), 403, "ACCESS_DENIED");
        assertThat(client.postJson(path + "/ADMIN", Map.of()).getStatus()).isEqualTo(204);
        assertThat(client.postJson(path + "/ADMIN", Map.of()).getStatus()).isEqualTo(204);
        assertThat(targetClient.getPath("/api/v1/admin/me").getStatus()).isEqualTo(200);
        assertThat(client.deletePath(path + "/ADMIN").getStatus()).isEqualTo(204);
        assertThat(client.deletePath(path + "/ADMIN").getStatus()).isEqualTo(204);
        error(targetClient.getPath("/api/v1/admin/me"), 403, "ACCESS_DENIED");
        assertThat(client.deletePath(path + "/USER").getStatus()).isEqualTo(204);
        assertThat(client.postJson(path + "/USER", Map.of()).getStatus()).isEqualTo(204);
        assertThat(targetClient.getPath("/api/v1/users/me").getStatus()).isEqualTo(200);
        error(client.deletePath("/api/v1/admin/users/" + admin + "/roles/ADMIN"), 409, "LAST_ADMIN_REQUIRED");
        error(client.postJson(path + "/SUPER_ADMIN", Map.of()), 404, "ROLE_NOT_FOUND");
        error(client.deletePath(path + "/UNKNOWN"), 404, "ROLE_NOT_FOUND");
        String absent = "/api/v1/admin/users/" + UUID.randomUUID() + "/roles";
        error(client.getPath(absent), 404, "USER_NOT_FOUND");
        error(client.postJson(absent + "/ADMIN", Map.of()), 404, "USER_NOT_FOUND");
        error(client.deletePath(absent + "/ADMIN"), 404, "USER_NOT_FOUND");
        assertThat(client.getPath("/api/v1/admin/users/not-a-uuid/roles").getStatus()).isEqualTo(400);
        error(client.getPath("/api/v1/future-feature"), 403, "ACCESS_DENIED");
        client.postJson("/api/v1/auth/logout", Map.of());
        error(client.getPath("/api/v1/admin/me"), 401, "AUTHENTICATION_REQUIRED");
    }
    @Test void csrfAndExplicitCorsRemainEnforcedForAdminMutations() throws Exception {
        UUID id = user("admin@example.com"); roles.bootstrap(id, "operator");
        var client = browser(); client.postJson("/api/v1/auth/login", loginBody("admin@example.com"));
        String path = "/api/v1/admin/users/" + id + "/roles/USER";
        error(client.send(post(path)), 403, "ACCESS_DENIED");
        error(client.send(delete(path)), 403, "ACCESS_DENIED");
        error(client.send(delete(path).header("X-CSRF-TOKEN", "forged")), 403, "ACCESS_DENIED");
        error(client.send(options(path).header("Origin", "https://evil.example").header("Access-Control-Request-Method", "DELETE")), 403, "ACCESS_DENIED");
        var preflight = client.send(options(path).header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "DELETE").header("Access-Control-Request-Headers", "X-CSRF-TOKEN"));
        assertThat(preflight.getStatus()).isEqualTo(200);
        assertThat(preflight.getHeader("Access-Control-Allow-Origin")).isEqualTo("http://localhost:5173");
        assertThat(preflight.getHeader("Access-Control-Allow-Credentials")).isEqualTo("true");
        assertThat(preflight.getHeader("Access-Control-Allow-Methods")).contains("DELETE");
    }
    @Test void customerInputCannotAssignAdminAndUnverifiedCustomerCannotBePromoted() throws Exception {
        var client = browser();
        var registration = client.postJson("/api/v1/auth/register", Map.of("email", "input@example.com", "password", PASSWORD, "roles", new String[]{"ADMIN"}, "role", "ADMIN"));
        assertThat(registration.getStatus()).isEqualTo(201);
        UUID target = UUID.fromString(client.json(registration).get("id").asText());
        assertThat(jdbc.queryForList("SELECT role_code FROM user_roles WHERE user_id=?", String.class, target)).containsExactly("USER");
        UUID admin = user("admin@example.com"); roles.bootstrap(admin, "operator");
        client.postJson("/api/v1/auth/login", loginBody("admin@example.com"));
        error(client.postJson("/api/v1/admin/users/" + target + "/roles/ADMIN", Map.of()), 409, "ADMIN_ACCOUNT_INELIGIBLE");
    }
}
