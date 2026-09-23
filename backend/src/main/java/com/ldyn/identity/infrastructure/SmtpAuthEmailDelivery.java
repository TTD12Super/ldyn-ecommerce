package com.ldyn.identity.infrastructure;

import com.ldyn.identity.application.AuthEmailDelivery;
import com.ldyn.identity.application.AuthFailure;
import com.ldyn.identity.domain.ChallengePurpose;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "ldyn.auth.mail.adapter", havingValue = "smtp")
@ConditionalOnProperty(name = "spring.mail.host")
@ConditionalOnBean(JavaMailSender.class)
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
        String link = properties.publicBaseUrl() + "/verify-email?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.from());
        message.setTo(recipient);
        message.setSubject(purpose == ChallengePurpose.VERIFY_EMAIL ? "Verify your LDYN email" : "Reset your LDYN password");
        message.setText("Use this link before " + expiresAt + ":\n" + link);
        try { sender.send(message); }
        catch (MailException error) { throw new AuthFailure(503, "EMAIL_DELIVERY_UNAVAILABLE", "Email delivery is unavailable"); }
    }
}
