package com.ldyn.identity.infrastructure;

import com.ldyn.identity.application.AuthFailure;
import com.ldyn.identity.support.MutableClock;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class LocalAuthRateLimiterTest {
    private AuthProperties properties(int keys) {
        return new AuthProperties(false, Duration.ofHours(8), Duration.ofDays(1), Duration.ofMinutes(30),
                List.of("https://shop.example.com"), 3, 2, Duration.ofMinutes(15), keys);
    }
    @Test void limitsAccountAcrossIpsAndRecoversAfterTemporaryWindow() {
        var clock = new MutableClock();
        var limiter = new LocalAuthRateLimiter(properties(100), new TokenSecrets(), clock);
        limiter.check("login", "ip1", "account");
        limiter.check("login", "ip2", "account");
        assertThatThrownBy(() -> limiter.check("login", "ip3", "account")).isInstanceOf(AuthFailure.class);
        clock.advance(Duration.ofMinutes(15));
        assertThatCode(() -> limiter.check("login", "ip3", "account")).doesNotThrowAnyException();
    }
    @Test void limitsOneIpAcrossAccountsAndBoundsMemory() {
        var limiter = new LocalAuthRateLimiter(properties(100), new TokenSecrets(), new MutableClock());
        for (int i = 0; i < 3; i++) limiter.check("register", "same-ip", "account" + i);
        assertThatThrownBy(() -> limiter.check("register", "same-ip", "another")).isInstanceOf(AuthFailure.class);
        var bounded = new LocalAuthRateLimiter(properties(1), new TokenSecrets(), new MutableClock());
        bounded.check("login", "one", null);
        assertThatThrownBy(() -> bounded.check("login", "two", null)).isInstanceOf(AuthFailure.class);
    }
    @Test void rejectsWildcardCredentialOriginsAndInsecureNonLocalOrigins() {
        assertThatThrownBy(() -> new AuthProperties(false, Duration.ofHours(8), Duration.ofDays(1), Duration.ofMinutes(30),
                List.of("https://*.example.com"), 3, 2, Duration.ofMinutes(15), 100)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AuthProperties(false, Duration.ofHours(8), Duration.ofDays(1), Duration.ofMinutes(30),
                List.of("http://example.com"), 3, 2, Duration.ofMinutes(15), 100)).isInstanceOf(IllegalArgumentException.class);
    }
}
