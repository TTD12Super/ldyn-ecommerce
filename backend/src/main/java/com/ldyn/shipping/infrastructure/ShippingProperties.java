package com.ldyn.shipping.infrastructure;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("ldyn.shipping")
public record ShippingProperties(String provider, boolean workerEnabled, Duration workerDelay, int batchSize) {
    public ShippingProperties {
        provider = provider == null || provider.isBlank() ? "disabled" : provider.trim().toLowerCase(java.util.Locale.ROOT);
        workerDelay = workerDelay == null || workerDelay.isNegative() || workerDelay.isZero() ? Duration.ofSeconds(30) : workerDelay;
        if (batchSize < 1 || batchSize > 100) batchSize = 10;
    }
}
