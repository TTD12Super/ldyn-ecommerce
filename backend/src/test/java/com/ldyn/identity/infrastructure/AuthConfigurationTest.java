package com.ldyn.identity.infrastructure;

import com.ldyn.identity.application.AuthFailure;
import com.ldyn.identity.domain.ChallengePurpose;
import com.ldyn.identity.web.AuthCookies;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.assertj.core.api.Assertions.*;

class AuthConfigurationTest {
    private AuthProperties properties(boolean localHttp) {
        return new AuthProperties(localHttp, Duration.ofHours(8), Duration.ofDays(1), Duration.ofMinutes(30),
                List.of(), 60, 10, Duration.ofMinutes(15), 10000);
    }
    @Test void productionCookiesAreHostOnlySecureHttpOnlyAndExpireExplicitly() {
        var response = new MockHttpServletResponse();
        new AuthCookies(properties(false)).issue(response, "synthetic-test-session");
        assertThat(response.getHeader("Set-Cookie")).contains("__Host-LDYN_SESSION=", "Path=/", "Secure", "HttpOnly", "SameSite=Lax", "Max-Age=28800")
                .doesNotContain("Domain=");
        var logout = new MockHttpServletResponse();
        new AuthCookies(properties(false)).clear(logout);
        assertThat(logout.getHeader("Set-Cookie")).contains("Max-Age=0", "Secure", "HttpOnly");
    }
    @Test void insecureCookiesRequireExplicitLocalProfileAndAreForbiddenInProduction() {
        assertThatThrownBy(() -> new AuthConfiguration(properties(true), new MockEnvironment())).isInstanceOf(IllegalStateException.class);
        assertThatCode(() -> new AuthConfiguration(properties(true), new MockEnvironment().withProperty("spring.profiles.active", "local")))
                .doesNotThrowAnyException();
        var production = new MockEnvironment(); production.setActiveProfiles("local", "production");
        assertThatThrownBy(() -> new AuthConfiguration(properties(true), production)).isInstanceOf(IllegalStateException.class);
    }
    @Test void unconfiguredMailNeverPretendsToDeliver() {
        var config = new AuthConfiguration(properties(false), new MockEnvironment());
        var mail = config.unavailableEmailDelivery();
        assertThatThrownBy(mail::requireAvailable).isInstanceOf(AuthFailure.class);
        assertThatThrownBy(() -> mail.send("user@example.com", ChallengePurpose.VERIFY_EMAIL, "test", Instant.now()))
                .isInstanceOf(AuthFailure.class);
    }
}
