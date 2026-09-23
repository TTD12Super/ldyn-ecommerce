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
    public AuthConfiguration(AuthProperties properties, AuthMailProperties mail, Environment environment) {
        if (properties.localHttp() && !environment.acceptsProfiles(Profiles.of("local", "test"))) {
            throw new IllegalStateException("HTTP authentication cookies require local or test profile");
        }
        if (properties.localHttp() && environment.acceptsProfiles(Profiles.of("prod", "production"))) {
            throw new IllegalStateException("Production authentication requires HTTPS cookies");
        }
        validateMailConfiguration(mail, environment);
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

    static void validateMailConfiguration(AuthMailProperties mail, Environment environment) {
        if ("file".equals(mail.adapter()) && !environment.acceptsProfiles(Profiles.of("local", "test"))) {
            throw new IllegalStateException("The file mail adapter is only available in local or test profiles");
        }
        if (!"smtp".equals(mail.adapter())) return;

        String host = configured(environment, "spring.mail.host", "MAIL_HOST");
        String username = configured(environment, "spring.mail.username", "MAIL_USERNAME");
        String password = configured(environment, "spring.mail.password", "MAIL_PASSWORD");
        String port = configured(environment, "spring.mail.port", "MAIL_PORT");
        if (host == null || username == null || password == null || port == null) {
            throw new IllegalStateException("SMTP mail adapter requires MAIL_HOST, MAIL_PORT, MAIL_USERNAME and MAIL_PASSWORD");
        }
        try {
            int value = Integer.parseInt(port);
            if (value < 1 || value > 65535) throw new NumberFormatException();
        } catch (NumberFormatException error) {
            throw new IllegalStateException("SMTP mail port must be between 1 and 65535");
        }
        if (mail.from().equals("no-reply@local.ldyn") || mail.publicBaseUrl().startsWith("http://127.0.0.1")
                || mail.publicBaseUrl().startsWith("http://localhost")) {
            throw new IllegalStateException("SMTP mail adapter requires an explicit sender and frontend base URL");
        }
    }

    private static String configured(Environment environment, String property, String environmentVariable) {
        String value = environment.getProperty(property);
        if (value == null || value.isBlank()) value = environment.getProperty(environmentVariable);
        return value == null || value.isBlank() ? null : value.trim();
    }
}
