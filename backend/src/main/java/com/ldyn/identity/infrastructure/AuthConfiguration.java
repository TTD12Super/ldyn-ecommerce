package com.ldyn.identity.infrastructure;

import com.ldyn.identity.application.AuthEmailDelivery;
import com.ldyn.identity.application.AuthFailure;
import com.ldyn.identity.application.AuthRateLimiter;
import com.ldyn.identity.domain.ChallengePurpose;
import java.time.Clock;
import java.time.Instant;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({AuthProperties.class, AuthMailProperties.class})
public class AuthConfiguration {
    @Bean Clock authClock() { return Clock.systemUTC(); }
    @Bean PasswordEncoder passwordEncoder() {
        return new Argon2PasswordEncoder(16, 32, 1, 32768, 3);
    }
    public AuthConfiguration(AuthProperties properties, Environment environment) {
        if (properties.localHttp() && !environment.acceptsProfiles(Profiles.of("local", "test"))) {
            throw new IllegalStateException("HTTP authentication cookies require local or test profile");
        }
        if (properties.localHttp() && environment.acceptsProfiles(Profiles.of("prod", "production"))) {
            throw new IllegalStateException("Production authentication requires HTTPS cookies");
        }
    }
    @Bean @ConditionalOnMissingBean(AuthRateLimiter.class)
    AuthRateLimiter authRateLimiter(AuthProperties properties, TokenSecrets secrets, Clock clock) {
        return new LocalAuthRateLimiter(properties, secrets, clock);
    }
    @Bean
    @ConditionalOnMissingBean(AuthEmailDelivery.class)
    @ConditionalOnProperty(name = "ldyn.auth.mail.adapter", havingValue = "disabled", matchIfMissing = true)
    AuthEmailDelivery unavailableEmailDelivery() {
        return new AuthEmailDelivery() {
            @Override public void requireAvailable() {
                throw new AuthFailure(503, "EMAIL_DELIVERY_UNAVAILABLE", "Email delivery is unavailable");
            }
            @Override public void send(String recipient, ChallengePurpose purpose, String token, Instant expiresAt) {
                requireAvailable();
            }
        };
    }
}
