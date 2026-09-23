package com.ldyn.identity.infrastructure;

import com.ldyn.identity.application.AuthEmailDelivery;
import com.ldyn.identity.application.AuthFailure;
import com.ldyn.identity.domain.ChallengePurpose;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Profile("local")
@ConditionalOnProperty(name = "ldyn.auth.mail.adapter", havingValue = "file")
class FileAuthEmailDeliveryConfiguration {
    @Bean AuthEmailDelivery fileAuthEmailDelivery(AuthMailProperties properties) {
        return new FileAuthEmailDelivery(properties);
    }
}

final class FileAuthEmailDelivery implements AuthEmailDelivery {
    private final AuthMailProperties properties;
    FileAuthEmailDelivery(AuthMailProperties properties) { this.properties = properties; }

    @Override public void requireAvailable() {
        try { Files.createDirectories(Path.of(properties.directory())); }
        catch (IOException error) { throw unavailable(); }
    }

    @Override public void send(String recipient, ChallengePurpose purpose, String token, Instant expiresAt) {
        requireAvailable();
        String link = properties.publicBaseUrl() + "/verify-email?token=" + token;
        String message = "To: " + recipient + "\nPurpose: " + purpose + "\nExpires: " + expiresAt + "\n\nOpen this link to continue:\n" + link + "\n";
        Path target = Path.of(properties.directory(), UUID.randomUUID() + ".txt");
        try { Files.writeString(target, message, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW); }
        catch (IOException error) { throw unavailable(); }
    }

    private static AuthFailure unavailable() { return new AuthFailure(503, "EMAIL_DELIVERY_UNAVAILABLE", "Email delivery is unavailable"); }
}
