package com.ldyn.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.ldyn.identity.application.AuthFailure;
import com.ldyn.identity.domain.ChallengePurpose;
import jakarta.mail.Session;
import jakarta.mail.Multipart;
import jakarta.mail.internet.MimeMessage;
import java.time.Instant;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

class SmtpAuthEmailDeliveryTest {
    private final AuthMailProperties properties = new AuthMailProperties(
            "smtp", "no-reply@example.com", "LDYN", "https://shop.example.com", "target/mail");

    @Test void verificationUsesHtmlAndPlainTextWithVerificationLink() throws Exception {
        JavaMailSender sender = mock(JavaMailSender.class);
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(sender.createMimeMessage()).thenReturn(message);
        var delivery = new SmtpAuthEmailDelivery(sender, properties);

        delivery.send("customer@example.com", ChallengePurpose.VERIFY_EMAIL, "token-value",
                Instant.parse("2026-09-23T00:00:00Z"));

        verify(sender).send(message);
        assertThat(message.getSubject()).isEqualTo("Verify your LDYN account");
        assertThat(body(message)).contains("verify-email?token=token-value", "Verify email");
        assertThat(message.getFrom()[0].toString()).contains("LDYN");
    }

    @Test void resetUsesResetPasswordLink() throws Exception {
        JavaMailSender sender = mock(JavaMailSender.class);
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(sender.createMimeMessage()).thenReturn(message);
        new SmtpAuthEmailDelivery(sender, properties).send("customer@example.com", ChallengePurpose.RESET_PASSWORD,
                "reset-token", Instant.parse("2026-09-23T00:00:00Z"));

        assertThat(message.getSubject()).isEqualTo("Reset your LDYN password");
        assertThat(body(message)).contains("reset-password?token=reset-token")
                .doesNotContain("verify-email");
    }

    @Test void providerFailureIsSanitized() {
        JavaMailSender sender = mock(JavaMailSender.class);
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(sender.createMimeMessage()).thenReturn(message);
        doThrow(new MailSendException("smtp password leaked here")).when(sender).send(message);

        assertThatThrownBy(() -> new SmtpAuthEmailDelivery(sender, properties).send(
                "customer@example.com", ChallengePurpose.VERIFY_EMAIL, "raw-token", Instant.now()))
                .isInstanceOf(AuthFailure.class)
                .hasMessage("Email delivery is unavailable")
                .hasNoCause();
    }

    private static String body(MimeMessage message) throws Exception {
        return flatten(message.getContent());
    }

    private static String flatten(Object content) throws Exception {
        if (content instanceof Multipart multipart) {
            StringBuilder value = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) value.append(flatten(multipart.getBodyPart(i).getContent()));
            return value.toString();
        }
        return String.valueOf(content);
    }
}
