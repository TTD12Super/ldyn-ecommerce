package com.ldyn.inventory.infrastructure;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("ldyn.inventory")
public record InventoryProperties(@DefaultValue("15m") Duration reservationTtl,
        @DefaultValue("100") int expiryBatchSize) {
    public InventoryProperties {
        if (reservationTtl == null || reservationTtl.compareTo(Duration.ofSeconds(1)) < 0
                || reservationTtl.compareTo(Duration.ofDays(1)) > 0 || expiryBatchSize < 1 || expiryBatchSize > 1000) {
            throw new IllegalArgumentException("Invalid inventory expiry configuration");
        }
    }
}
