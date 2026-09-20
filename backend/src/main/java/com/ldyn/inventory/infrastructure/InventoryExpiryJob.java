package com.ldyn.inventory.infrastructure;

import com.ldyn.inventory.application.InventoryService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "ldyn.inventory.expiry-enabled", havingValue = "true", matchIfMissing = true)
public class InventoryExpiryJob {
    private final InventoryRepository repository;
    private final InventoryService service;
    private final InventoryProperties properties;
    public InventoryExpiryJob(InventoryRepository repository, InventoryService service, InventoryProperties properties) {
        this.repository = repository; this.service = service; this.properties = properties;
    }
    @Scheduled(fixedDelayString = "${ldyn.inventory.expiry-delay:PT30S}", initialDelayString = "${ldyn.inventory.expiry-delay:PT30S}")
    public void run() {
        // ponytail: sequential cleanup; use SKIP LOCKED workers if measured cleanup lag requires it.
        for (var product : repository.expiredProducts(properties.expiryBatchSize())) service.expire(product);
    }
}
