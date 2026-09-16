package com.ldyn.identity;

import com.fasterxml.jackson.databind.JsonNode;
import com.ldyn.identity.domain.ChallengePurpose;
import com.ldyn.identity.support.AuthPostgresSupport;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import static org.assertj.core.api.Assertions.*;

/** Level 4: real TCP/HTTP, embedded server, Spring Security, PostgreSQL and a test-only mailbox. */
class AuthSystemIT extends AuthPostgresSupport {
    @LocalServerPort private int port;
    private URI uri(String path) { return URI.create("http://localhost:" + port + path); }
    private HttpResponse<String> get(HttpClient client, String path) throws Exception {
        return client.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }
    private HttpResponse<String> post(HttpClient client, String path, Object body) throws Exception {
        JsonNode csrf = mapper.readTree(get(client, "/api/v1/auth/csrf").body());
        return client.send(HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json").header(csrf.get("headerName").asText(), csrf.get("token").asText())
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body))).build(), HttpResponse.BodyHandlers.ofString());
    }
    @Test void guestRegistersVerifiesLogsInAccessesProfileResetsPasswordAndLogsOutOverRealHttp() throws Exception {
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ORIGINAL_SERVER);
        try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            String email = "system@example.com";
            assertThat(get(client, "/api/v1/users/me").statusCode()).isEqualTo(401);
            assertThat(post(client, "/api/v1/auth/register", loginBody(email)).statusCode()).isEqualTo(201);
            assertThat(post(client, "/api/v1/auth/login", loginBody(email)).statusCode()).isEqualTo(401);
            String verify = mailbox.token(email, ChallengePurpose.VERIFY_EMAIL);
            assertThat(post(client, "/api/v1/auth/email-verification/confirm", Map.of("token", verify)).statusCode()).isEqualTo(204);
            assertThat(post(client, "/api/v1/auth/login", loginBody(email)).statusCode()).isEqualTo(200);
            var profile = get(client, "/api/v1/users/me");
            assertThat(profile.statusCode()).isEqualTo(200);
            assertThat(mapper.readTree(profile.body()).get("emailVerified").asBoolean()).isTrue();
            String oldCookie = cookies.getCookieStore().getCookies().stream().filter(c -> c.getName().equals("LDYN_SESSION")).findFirst().orElseThrow().getValue();
            assertThat(post(client, "/api/v1/auth/password-reset/request", Map.of("email", email)).statusCode()).isEqualTo(202);
            String reset = mailbox.token(email, ChallengePurpose.RESET_PASSWORD);
            String replacement = "the replacement passphrase3!";
            assertThat(post(client, "/api/v1/auth/password-reset/confirm", Map.of("token", reset, "newPassword", replacement)).statusCode()).isEqualTo(204);
            assertThat(get(client, "/api/v1/users/me").statusCode()).isEqualTo(401);
            try (var replay = HttpClient.newHttpClient()) {
                var denied = replay.send(HttpRequest.newBuilder(uri("/api/v1/users/me"))
                        .header("Cookie", "LDYN_SESSION=" + oldCookie).GET().build(), HttpResponse.BodyHandlers.ofString());
                assertThat(denied.statusCode()).isEqualTo(401);
            }
            assertThat(post(client, "/api/v1/auth/login", loginBody(email)).statusCode()).isEqualTo(401);
            assertThat(post(client, "/api/v1/auth/login", Map.of("email", email, "password", replacement)).statusCode()).isEqualTo(200);
            assertThat(post(client, "/api/v1/auth/logout", Map.of()).statusCode()).isEqualTo(204);
            assertThat(get(client, "/api/v1/users/me").statusCode()).isEqualTo(401);
            assertThat(post(client, "/api/v1/auth/logout", Map.of()).statusCode()).isEqualTo(204);
        }
    }
}
