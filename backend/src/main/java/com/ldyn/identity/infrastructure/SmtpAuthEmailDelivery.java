package com.ldyn.identity.infrastructure;

import com.ldyn.identity.application.AuthEmailDelivery;
import com.ldyn.identity.application.AuthFailure;
import com.ldyn.identity.domain.ChallengePurpose;
import java.time.Instant;
import jakarta.mail.MessagingException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "ldyn.auth.mail.adapter", havingValue = "smtp")
class SmtpAuthEmailDeliveryConfiguration {
    @Bean AuthEmailDelivery smtpAuthEmailDelivery(JavaMailSender sender, AuthMailProperties properties) {
        return new SmtpAuthEmailDelivery(sender, properties);
    }
}

final class SmtpAuthEmailDelivery implements AuthEmailDelivery {
    private final JavaMailSender sender;
    private final AuthMailProperties properties;
    SmtpAuthEmailDelivery(JavaMailSender sender, AuthMailProperties properties) { this.sender = sender; this.properties = properties; }

    @Override public void requireAvailable() { }

    @Override public void send(String recipient, ChallengePurpose purpose, String token, Instant expiresAt) {
        if (recipient == null || recipient.isBlank() || recipient.indexOf('\r') >= 0 || recipient.indexOf('\n') >= 0) {
            throw unavailable();
        }
        try {
            var message = sender.createMimeMessage();
            var helper = new MimeMessageHelper(message, true, java.nio.charset.StandardCharsets.UTF_8.name());
            helper.setFrom(properties.from(), properties.fromName());
            helper.setTo(recipient);
            helper.setSubject(AuthEmailTemplate.subject(purpose));
            String link = AuthEmailTemplate.link(properties, purpose, token);
            helper.setText(AuthEmailTemplate.plainText(purpose, link, expiresAt), AuthEmailTemplate.html(purpose, link, expiresAt));
            sender.send(message);
        } catch (MessagingException | MailException | java.io.UnsupportedEncodingException error) {
            throw unavailable();
        }
    }

    private static AuthFailure unavailable() {
        return new AuthFailure(503, "EMAIL_DELIVERY_UNAVAILABLE", "Email delivery is unavailable");
    }
}
