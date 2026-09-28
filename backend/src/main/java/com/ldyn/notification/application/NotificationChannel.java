package com.ldyn.notification.application;

public interface NotificationChannel {
    String name();
    Delivery send(Message message);

    record Message(String recipient, String subject, String body, String locale) { }
    record Delivery(String providerMessageId) { }
}
