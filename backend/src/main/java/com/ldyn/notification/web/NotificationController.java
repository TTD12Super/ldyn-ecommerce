package com.ldyn.notification.web;

import com.ldyn.notification.application.NotificationService;
import com.ldyn.notification.infrastructure.NotificationRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/notifications")
public class NotificationController {
    private final NotificationService service;
    public NotificationController(NotificationService service) { this.service = service; }

    @GetMapping
    public List<NotificationResponse> list() { return service.list().stream().map(NotificationResponse::from).toList(); }

    @PostMapping("/{id}/retry")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retry(@PathVariable UUID id) { service.retry(id); }

    public record NotificationResponse(UUID id, UUID sourceEventId, String eventType, String notificationType,
            String recipient, String channel, String locale, String templateKey, String templateVersion,
            String status, int attempts, String providerMessageId, String lastError) {
        static NotificationResponse from(NotificationRepository.Notification value) {
            return new NotificationResponse(value.id(), value.sourceEventId(), value.eventType(), value.notificationType(), value.recipient(), value.channel(), value.locale(), value.templateKey(), value.templateVersion(), value.status(), value.attempts(), value.providerMessageId(), value.lastError());
        }
    }
}
