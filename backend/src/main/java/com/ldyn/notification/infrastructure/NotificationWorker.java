package com.ldyn.notification.infrastructure;

import com.ldyn.notification.application.NotificationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class NotificationWorker {
    private final NotificationService service;
    private final NotificationProperties properties;
    public NotificationWorker(NotificationService service, NotificationProperties properties) { this.service = service; this.properties = properties; }
    @Scheduled(fixedDelayString = "${LDYN_NOTIFICATION_WORKER_DELAY_MS:15000}")
    public void run() { if (properties.workerEnabled()) service.processPending(); }
}
