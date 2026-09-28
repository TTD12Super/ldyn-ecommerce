package com.ldyn.notification.infrastructure;

import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("ldyn.notifications")
public record NotificationProperties(String adapter, String directory, boolean workerEnabled, Duration workerDelay, int batchSize) {
    public NotificationProperties {
        adapter = adapter == null || adapter.isBlank() ? "file" : adapter.trim().toLowerCase(java.util.Locale.ROOT);
        directory = directory == null || directory.isBlank() ? Path.of(System.getProperty("java.io.tmpdir"), "ldyn-notifications").toString() : directory.trim();
        workerDelay = workerDelay == null || workerDelay.isZero() || workerDelay.isNegative() ? Duration.ofSeconds(15) : workerDelay;
        if (batchSize < 1 || batchSize > 100) batchSize = 20;
        if (!java.util.Set.of("file", "smtp", "disabled").contains(adapter)) throw new IllegalArgumentException("Unsupported notification adapter");
    }
}
