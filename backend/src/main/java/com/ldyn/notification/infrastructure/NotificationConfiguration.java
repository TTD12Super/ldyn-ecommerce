package com.ldyn.notification.infrastructure;

import com.ldyn.notification.application.NotificationChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(NotificationProperties.class)
@EnableScheduling
public class NotificationConfiguration {
    @Bean
    NotificationChannel emailNotificationChannel(NotificationProperties properties, org.springframework.beans.factory.ObjectProvider<org.springframework.mail.javamail.JavaMailSender> sender) {
        if ("smtp".equals(properties.adapter()) && sender.getIfAvailable() != null) {
            var mail = sender.getIfAvailable();
            return new NotificationChannel() {
                public String name() { return "EMAIL"; }
                public Delivery send(Message message) {
                    try { var mime = mail.createMimeMessage(); var helper = new org.springframework.mail.javamail.MimeMessageHelper(mime, StandardCharsets.UTF_8.name()); helper.setTo(message.recipient()); helper.setSubject(message.subject()); helper.setText(message.body(), false); mail.send(mime); return new Delivery(UUID.randomUUID().toString()); }
                    catch (Exception error) { throw new IllegalStateException("SMTP delivery failed", error); }
                }
            };
        }
        if ("disabled".equals(properties.adapter())) return new NotificationChannel() { public String name() { return "EMAIL"; } public Delivery send(Message message) { throw new IllegalStateException("Notification delivery is disabled"); } };
        return new NotificationChannel() {
            public String name() { return "EMAIL"; }
            public Delivery send(Message message) {
                try { Path dir = Path.of(properties.directory()); Files.createDirectories(dir); Path file = dir.resolve(UUID.randomUUID() + ".eml"); Files.writeString(file, "To: " + message.recipient() + "\nSubject: " + message.subject() + "\n\n" + message.body(), StandardCharsets.UTF_8); return new Delivery(file.getFileName().toString()); }
                catch (Exception error) { throw new IllegalStateException("Local notification delivery failed", error); }
            }
        };
    }
}
