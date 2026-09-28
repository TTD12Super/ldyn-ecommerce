package com.ldyn.shipping.infrastructure;

import com.ldyn.shipping.application.ShippingService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "ldyn.shipping.worker-enabled", havingValue = "true", matchIfMissing = true)
public class ShippingWorker {
    private final ShippingService service;
    public ShippingWorker(ShippingService service) { this.service = service; }
    @Scheduled(fixedDelayString = "${ldyn.shipping.worker-delay:PT30S}", initialDelayString = "${ldyn.shipping.worker-delay:PT30S}")
    public void run() { service.processPending(); }
}
