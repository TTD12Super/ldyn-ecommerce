package com.ldyn.identity;

import com.ldyn.identity.support.AuthPostgresSupport;
import com.ldyn.identity.support.MockBrowser;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import static org.assertj.core.api.Assertions.*;

@TestPropertySource(properties = {"ldyn.auth.account-limit=2", "ldyn.auth.ip-limit=4"})
class AuthRateLimitContractIT extends AuthPostgresSupport {
    @Test void resendAndLoginHaveTemporaryAccountLimitsWithStableErrors() throws Exception {
        var client = new MockBrowser(mvc, mapper);
        for (String route : new String[]{"/api/v1/auth/email-verification/request", "/api/v1/auth/password-reset/request"}) {
            for (int i = 0; i < 2; i++) assertThat(client.postJson(route, Map.of("email", "unknown@example.com")).getStatus()).isEqualTo(202);
            var limited = client.postJson(route, Map.of("email", "unknown@example.com"));
            assertThat(limited.getStatus()).isEqualTo(429);
            assertThat(client.json(limited).get("code").asText()).isEqualTo("RATE_LIMITED");
            assertThat(client.json(limited).get("requestId").asText()).isEqualTo("auth-contract-test");
        }
        for (int i = 0; i < 2; i++) assertThat(client.postJson("/api/v1/auth/login", loginBody("unknown@example.com")).getStatus()).isEqualTo(401);
        assertThat(client.postJson("/api/v1/auth/login", loginBody("unknown@example.com")).getStatus()).isEqualTo(429);
        clock.advance(Duration.ofMinutes(15));
        assertThat(client.postJson("/api/v1/auth/login", loginBody("unknown@example.com")).getStatus()).isEqualTo(401);
    }
}
