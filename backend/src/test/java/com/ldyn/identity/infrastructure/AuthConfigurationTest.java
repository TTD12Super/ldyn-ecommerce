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
        var disabled = new AuthMailProperties("disabled", "no-reply@local.ldyn", "LDYN", "http://127.0.0.1:5173", "target/mail");
        assertThatThrownBy(() -> new AuthConfiguration(properties(true), disabled, new MockEnvironment())).isInstanceOf(IllegalStateException.class);
        assertThatCode(() -> new AuthConfiguration(properties(true), disabled, new MockEnvironment().withProperty("spring.profiles.active", "local")))
                .doesNotThrowAnyException();
        var production = new MockEnvironment(); production.setActiveProfiles("local", "production");
        assertThatThrownBy(() -> new AuthConfiguration(properties(true), disabled, production)).isInstanceOf(IllegalStateException.class);
    }
    @Test void unconfiguredMailNeverPretendsToDeliver() {
        var config = new AuthConfiguration(properties(false), new AuthMailProperties("disabled", "no-reply@local.ldyn", "LDYN", "http://127.0.0.1:5173", "target/mail"), new MockEnvironment());
        var mail = config.unavailableEmailDelivery();
        assertThatThrownBy(mail::requireAvailable).isInstanceOf(AuthFailure.class);
        assertThatThrownBy(() -> mail.send("user@example.com", ChallengePurpose.VERIFY_EMAIL, "test", Instant.now()))
                .isInstanceOf(AuthFailure.class);
    }

    @Test void smtpConfigurationFailsFastWhenRequiredValuesAreMissing() {
        var mail = new AuthMailProperties("smtp", "no-reply@example.com", "LDYN", "https://shop.example.com", "target/mail");
        assertThatThrownBy(() -> AuthConfiguration.validateMailConfiguration(mail, new MockEnvironment()
                .withProperty("spring.mail.host", "smtp.example.com")
                .withProperty("spring.mail.port", "587")
                .withProperty("spring.mail.username", "mailer@example.com")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MAIL_PASSWORD");
    }

    @Test void smtpConfigurationAcceptsCompleteExternalConfiguration() {
        var mail = new AuthMailProperties("smtp", "no-reply@example.com", "LDYN", "https://shop.example.com", "target/mail");
        assertThatCode(() -> AuthConfiguration.validateMailConfiguration(mail, new MockEnvironment()
                .withProperty("spring.mail.host", "smtp.example.com")
                .withProperty("spring.mail.port", "587")
                .withProperty("spring.mail.username", "mailer@example.com")
                .withProperty("spring.mail.password", "app-password"))).doesNotThrowAnyException();
    }

    @Test void fileAdapterIsRejectedOutsideLocalAndTestProfiles() {
        var mail = new AuthMailProperties("file", "no-reply@example.com", "LDYN", "https://shop.example.com", "target/mail");
        assertThatThrownBy(() -> AuthConfiguration.validateMailConfiguration(mail, new MockEnvironment()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("local or test");
    }
}
