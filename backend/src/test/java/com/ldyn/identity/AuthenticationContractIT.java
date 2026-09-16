package com.ldyn.identity;

import com.ldyn.identity.domain.ChallengePurpose;
import com.ldyn.identity.support.AuthPostgresSupport;
import com.ldyn.identity.support.MockBrowser;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

class AuthenticationContractIT extends AuthPostgresSupport {
    private MockBrowser browser() { return new MockBrowser(mvc, mapper); }
    private void error(MockHttpServletResponse response, int status, String code) throws Exception {
        assertThat(response.getStatus()).isEqualTo(status);
        var json = mapper.readTree(response.getContentAsString());
        assertThat(json.properties()).extracting(Map.Entry::getKey)
                .containsExactlyInAnyOrder("code", "message", "requestId", "fieldErrors");
        assertThat(json.get("code").asText()).isEqualTo(code);
        assertThat(json.get("requestId").asText()).isEqualTo("auth-contract-test");
        assertThat(json.get("fieldErrors").isArray()).isTrue();
        assertThat(response.getContentAsString()).doesNotContain("password_hash", "SELECT ", "token_hash", "stackTrace");
    }
    @Test void registrationNormalizesRejectsDuplicatesInvalidEmailPasswordAndMalformedJson() throws Exception {
        var client = browser();
        var registered = client.postJson("/api/v1/auth/register", loginBody("  Buyer@Outlook.COM "));
        assertThat(registered.getStatus()).isEqualTo(201);
        var json = client.json(registered);
        assertThat(json.get("email").asText()).isEqualTo("buyer@outlook.com");
        assertThat(json.get("emailVerified").asBoolean()).isFalse();
        assertThat(json.properties()).extracting(Map.Entry::getKey)
                .containsExactlyInAnyOrder("id", "email", "emailVerified", "createdAt");
        error(client.postJson("/api/v1/auth/register", loginBody("buyer@outlook.com")), 409, "IDENTITY_CONFLICT");
        error(client.postJson("/api/v1/auth/register", loginBody("23232323sadasd")), 400, "VALIDATION_FAILED");
        error(client.postJson("/api/v1/auth/register", Map.of("email", "new@example.com", "password", "short")), 400, "VALIDATION_FAILED");
        error(client.postJson("/api/v1/auth/register", Map.of("email", "new@example.com", "password", "x".repeat(129))), 400, "VALIDATION_FAILED");
        error(client.postRaw("/api/v1/auth/register", "{"), 400, "BAD_REQUEST");
        error(client.getPath("/api/v1/users/me"), 401, "AUTHENTICATION_REQUIRED");
    }
    @Test void verificationResendInvalidatesOldTokenAndEnforcesExpirySingleUseAndPurpose() throws Exception {
        var client = browser(); String email = "verification@example.com";
        assertThat(client.postJson("/api/v1/auth/register", loginBody(email)).getStatus()).isEqualTo(201);
        String old = mailbox.token(email, ChallengePurpose.VERIFY_EMAIL);
        error(client.postJson("/api/v1/auth/login", loginBody(email)), 401, "INVALID_CREDENTIALS");
        assertThat(client.postJson("/api/v1/auth/email-verification/request", Map.of("email", email)).getStatus()).isEqualTo(202);
        String latest = mailbox.token(email, ChallengePurpose.VERIFY_EMAIL);
        error(client.postJson("/api/v1/auth/email-verification/confirm", Map.of("token", old)), 400, "INVALID_CHALLENGE");
        error(client.postJson("/api/v1/auth/email-verification/confirm", Map.of("token", "a".repeat(43))), 400, "INVALID_CHALLENGE");
        error(client.postJson("/api/v1/auth/password-reset/confirm", Map.of("token", latest, "newPassword", PASSWORD)), 400, "INVALID_CHALLENGE");
        assertThat(client.postJson("/api/v1/auth/email-verification/confirm", Map.of("token", latest)).getStatus()).isEqualTo(204);
        error(client.postJson("/api/v1/auth/email-verification/confirm", Map.of("token", latest)), 400, "INVALID_CHALLENGE");
        var known = client.postJson("/api/v1/auth/email-verification/request", Map.of("email", email));
        var unknown = client.postJson("/api/v1/auth/email-verification/request", Map.of("email", "missing@example.com"));
        assertThat(known.getContentAsString()).isEqualTo(unknown.getContentAsString());
        service.register("expired@example.com", PASSWORD);
        String expired = mailbox.token("expired@example.com", ChallengePurpose.VERIFY_EMAIL);
        clock.advance(Duration.ofDays(1));
        error(client.postJson("/api/v1/auth/email-verification/confirm", Map.of("token", expired)), 400, "INVALID_CHALLENGE");
    }
    @Test void loginHasGenericFailureAndSafeProfileSessionRotatesExpiresAndLogoutRevokes() throws Exception {
        String email = "login@example.com"; verifiedCustomer(email); var client = browser();
        var wrong = client.postJson("/api/v1/auth/login", Map.of("email", email, "password", "wrong passphrase"));
        var unknown = client.postJson("/api/v1/auth/login", loginBody("unknown@example.com"));
        error(wrong, 401, "INVALID_CREDENTIALS"); error(unknown, 401, "INVALID_CREDENTIALS");
        assertThat(wrong.getContentAsString()).isEqualTo(unknown.getContentAsString());
        var login = client.postJson("/api/v1/auth/login", loginBody(email));
        assertThat(login.getStatus()).isEqualTo(200);
        assertThat(login.getHeaders("Set-Cookie")).anySatisfy(value ->
                assertThat(value).contains("LDYN_SESSION=", "HttpOnly", "Path=/", "SameSite=Lax", "Max-Age=28800"));
        String previous = client.session();
        assertThat(client.postJson("/api/v1/auth/login", loginBody(email)).getStatus()).isEqualTo(200);
        assertThat(client.session()).isNotEqualTo(previous);
        var replay = browser(); replay.session(previous);
        error(replay.getPath("/api/v1/users/me"), 401, "AUTHENTICATION_REQUIRED");
        var profile = client.json(client.getPath("/api/v1/users/me"));
        assertThat(profile.properties()).extracting(Map.Entry::getKey).containsExactlyInAnyOrder("id", "email", "emailVerified", "createdAt");
        String session = client.session();
        assertThat(client.postJson("/api/v1/auth/logout", Map.of()).getStatus()).isEqualTo(204);
        assertThat(client.postJson("/api/v1/auth/logout", Map.of()).getStatus()).isEqualTo(204);
        client.session(session);
        error(client.getPath("/api/v1/users/me"), 401, "AUTHENTICATION_REQUIRED");
        assertThat(client.postJson("/api/v1/auth/login", loginBody(email)).getStatus()).isEqualTo(200);
        clock.advance(Duration.ofHours(8));
        error(client.getPath("/api/v1/users/me"), 401, "AUTHENTICATION_REQUIRED");
    }
    @Test void resetIsGenericSingleUseExpiresAndRevokesAllSessions() throws Exception {
        String email = "reset@example.com"; verifiedCustomer(email); var client = browser(); var second = browser();
        client.postJson("/api/v1/auth/login", loginBody(email)); second.postJson("/api/v1/auth/login", loginBody(email));
        String prior = client.session(); String other = second.session();
        var known = client.postJson("/api/v1/auth/password-reset/request", Map.of("email", email));
        var unknown = client.postJson("/api/v1/auth/password-reset/request", Map.of("email", "missing@example.com"));
        assertThat(known.getStatus()).isEqualTo(202);
        assertThat(known.getContentAsString()).isEqualTo(unknown.getContentAsString());
        String first = mailbox.token(email, ChallengePurpose.RESET_PASSWORD);
        client.postJson("/api/v1/auth/password-reset/request", Map.of("email", email));
        String token = mailbox.token(email, ChallengePurpose.RESET_PASSWORD);
        String newPassword = "another secure passphrase2!";
        error(client.postJson("/api/v1/auth/password-reset/confirm", Map.of("token", first, "newPassword", newPassword)), 400, "INVALID_CHALLENGE");
        error(client.postJson("/api/v1/auth/password-reset/confirm", Map.of("token", "x".repeat(43), "newPassword", newPassword)), 400, "INVALID_CHALLENGE");
        error(client.postJson("/api/v1/auth/password-reset/confirm", Map.of("token", token, "newPassword", "short")), 400, "VALIDATION_FAILED");
        assertThat(client.postJson("/api/v1/auth/password-reset/confirm", Map.of("token", token, "newPassword", newPassword)).getStatus()).isEqualTo(204);
        error(client.postJson("/api/v1/auth/password-reset/confirm", Map.of("token", token, "newPassword", newPassword)), 400, "INVALID_CHALLENGE");
        client.session(prior); second.session(other);
        error(client.getPath("/api/v1/users/me"), 401, "AUTHENTICATION_REQUIRED");
        error(second.getPath("/api/v1/users/me"), 401, "AUTHENTICATION_REQUIRED");
        error(client.postJson("/api/v1/auth/login", loginBody(email)), 401, "INVALID_CREDENTIALS");
        assertThat(client.postJson("/api/v1/auth/login", Map.of("email", email, "password", newPassword)).getStatus()).isEqualTo(200);
        client.postJson("/api/v1/auth/password-reset/request", Map.of("email", email));
        String expired = mailbox.token(email, ChallengePurpose.RESET_PASSWORD);
        clock.advance(Duration.ofMinutes(30));
        error(client.postJson("/api/v1/auth/password-reset/confirm", Map.of("token", expired, "newPassword", PASSWORD)), 400, "INVALID_CHALLENGE");
    }
    @Test void csrfCorsAndSuspendedAccountCannotBeBypassed() throws Exception {
        var client = browser();
        error(client.send(post("/api/v1/auth/register").contentType("application/json").content(mapper.writeValueAsString(loginBody("csrf@example.com")))), 403, "ACCESS_DENIED");
        error(client.send(post("/api/v1/auth/logout").header("X-CSRF-TOKEN", "forged")), 403, "ACCESS_DENIED");
        error(client.send(get("/api/v1/auth/csrf").header("Origin", "https://evil.example")), 403, "ACCESS_DENIED");
        var preflight = client.send(options("/api/v1/auth/login").header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST").header("Access-Control-Request-Headers", "Content-Type,X-CSRF-TOKEN"));
        assertThat(preflight.getStatus()).isEqualTo(200);
        assertThat(preflight.getHeader("Access-Control-Allow-Origin")).isEqualTo("http://localhost:5173");
        assertThat(preflight.getHeader("Access-Control-Allow-Credentials")).isEqualTo("true");
        verifiedCustomer("suspended@example.com");
        client.postJson("/api/v1/auth/login", loginBody("suspended@example.com"));
        jdbc.update("UPDATE users SET status = 'SUSPENDED' WHERE email = ?", "suspended@example.com");
        error(client.getPath("/api/v1/users/me"), 401, "AUTHENTICATION_REQUIRED");
        error(client.postJson("/api/v1/auth/login", loginBody("suspended@example.com")), 401, "INVALID_CREDENTIALS");
    }
    @Test void unavailableDeliveryFailsClosedWithoutRevealingAccountExistenceOrPersistingRegistration() throws Exception {
        verifiedCustomer("existing@example.com"); mailbox.unavailable(); var client = browser();
        error(client.postJson("/api/v1/auth/register", loginBody("delivery@example.com")), 503, "EMAIL_DELIVERY_UNAVAILABLE");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM users WHERE email = 'delivery@example.com'", Integer.class)).isZero();
        for (String path : new String[]{"email-verification", "password-reset"}) {
            var known = client.postJson("/api/v1/auth/" + path + "/request", Map.of("email", "existing@example.com"));
            var unknown = client.postJson("/api/v1/auth/" + path + "/request", Map.of("email", "unknown@example.com"));
            error(known, 503, "EMAIL_DELIVERY_UNAVAILABLE");
            assertThat(known.getContentAsString()).isEqualTo(unknown.getContentAsString());
        }
    }
    @Test void everyRequestDtoRejectsMissingOrMalformedFieldsAndDoesNotEchoSecrets() throws Exception {
        var client = browser();
        for (String route : new String[]{"register", "login", "email-verification/request", "password-reset/request",
                "email-verification/confirm", "password-reset/confirm"}) {
            error(client.postJson("/api/v1/auth/" + route, Map.of()), 400, "VALIDATION_FAILED");
            error(client.postRaw("/api/v1/auth/" + route, "{"), 400, "BAD_REQUEST");
        }
        error(client.postJson("/api/v1/auth/login", loginBody("23232323sadasd")), 400, "VALIDATION_FAILED");
        for (String route : new String[]{"email-verification/request", "password-reset/request"}) {
            error(client.postJson("/api/v1/auth/" + route, Map.of("email", "not-an-email")), 400, "VALIDATION_FAILED");
        }
        var missingCsrf = client.send(post("/api/v1/auth/login").contentType("application/json")
                .content(mapper.writeValueAsString(loginBody("valid@example.com"))));
        error(missingCsrf, 403, "ACCESS_DENIED");
        error(client.send(options("/api/v1/auth/login").header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "DELETE")), 403, "ACCESS_DENIED");
        error(client.send(options("/api/v1/auth/login").header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST").header("Access-Control-Request-Headers", "X-Evil")), 403, "ACCESS_DENIED");
        var csrf = client.getPath("/api/v1/auth/csrf");
        assertThat(csrf.getHeader("Cache-Control")).contains("no-store");
        assertThat(csrf.getContentAsString()).doesNotContain("LDYN_SESSION");
        for (String route : new String[]{"/oauth2/authorization/google", "/login/oauth2/code/google"}) {
            error(client.getPath(route), 401, "AUTHENTICATION_REQUIRED");
        }
    }

}
