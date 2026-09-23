package com.ldyn.identity.infrastructure;

import com.ldyn.identity.domain.ChallengePurpose;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.assertj.core.api.Assertions.assertThat;

class FileAuthEmailDeliveryTest {
    @TempDir Path directory;

    @Test void localMailboxWritesVerificationLinkWithoutChangingTheToken() throws Exception {
        var delivery = new FileAuthEmailDelivery(new AuthMailProperties("file", "no-reply@local.ldyn", "LDYN",
                "http://127.0.0.1:5173", directory.toString()));
        String token = "token-value-123";
        delivery.requireAvailable();
        delivery.send("customer@example.com", ChallengePurpose.VERIFY_EMAIL, token, Instant.parse("2026-09-22T00:00:00Z"));

        Path message;
        try (var messages = Files.list(directory)) { message = messages.findFirst().orElseThrow(); }
        assertThat(Files.readString(message)).contains("To: customer@example.com", "/verify-email?token=" + token);
    }

    @Test void localMailboxWritesResetLinkForPasswordChallenges() throws Exception {
        var delivery = new FileAuthEmailDelivery(new AuthMailProperties("file", "no-reply@local.ldyn", "LDYN",
                "http://127.0.0.1:5173", directory.toString()));
        delivery.send("customer@example.com", ChallengePurpose.RESET_PASSWORD, "reset-token",
                Instant.parse("2026-09-22T00:00:00Z"));

        try (var messages = Files.list(directory)) {
            assertThat(Files.readString(messages.findFirst().orElseThrow())).contains("/reset-password?token=reset-token")
                    .doesNotContain("/verify-email");
        }
    }
}
