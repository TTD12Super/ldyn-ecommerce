package com.ldyn.notification.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ldyn.notification.infrastructure.NotificationProperties;
import com.ldyn.notification.infrastructure.NotificationRepository;
import com.ldyn.order.infrastructure.OrderRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {
    private final NotificationRepository repository;
    private final OrderRepository orders;
    private final ObjectMapper mapper;
    private final NotificationChannel email;
    private final NotificationProperties properties;

    public NotificationService(NotificationRepository repository, OrderRepository orders, ObjectMapper mapper,
            NotificationChannel email, NotificationProperties properties) {
        this.repository = repository; this.orders = orders; this.mapper = mapper; this.email = email; this.properties = properties;
    }

    @Transactional
    public int processPending() {
        int processed = 0;
        for (var event : repository.unhandledEvents(properties.batchSize())) {
            try { requestForEvent(event); } catch (Exception ignored) { /* retry on the next worker pass */ }
        }
        for (var notification : repository.pending(properties.batchSize())) {
            try {
                var delivery = email.send(new NotificationChannel.Message(notification.recipient(), notification.subject(), notification.body(), notification.locale()));
                repository.markSent(notification.id(), delivery.providerMessageId(), Instant.now());
            } catch (RuntimeException error) {
                repository.markFailed(notification.id(), error.getMessage(), Instant.now());
            }
            processed++;
        }
        return processed;
    }

    @Transactional
    public void retry(UUID id) { repository.retry(id); }

    @Transactional(readOnly = true)
    public java.util.List<NotificationRepository.Notification> list() { return repository.list(); }

    private void requestForEvent(NotificationRepository.OutboxEvent event) throws Exception {
        JsonNode payload = mapper.readTree(event.payload());
        UUID orderId = UUID.fromString(payload.path("orderId").asText());
        var order = orders.byId(orderId).orElseThrow();
        String type = event.eventType().equals("ShipmentRequested") ? "SHIPMENT_REQUESTED" : "ORDER_CONFIRMED";
        String subject = event.eventType().equals("ShipmentRequested") ? "LDYN shipping update" : "LDYN order confirmed";
        String body = event.eventType().equals("ShipmentRequested")
                ? "Your LDYN order " + order.orderNumber() + " is being prepared for shipment."
                : "Your LDYN order " + order.orderNumber() + " has been confirmed. Total: " + order.total() + " " + order.currency() + ".";
        repository.request(event.id(), event.eventType(), type, order.customerEmail(), "EMAIL", "en", "order." + type.toLowerCase(java.util.Locale.ROOT), "1", subject, body, Instant.now());
    }
}
