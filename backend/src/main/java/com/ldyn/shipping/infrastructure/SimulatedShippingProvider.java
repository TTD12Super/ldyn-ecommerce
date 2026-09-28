package com.ldyn.shipping.infrastructure;

import com.ldyn.shipping.application.ShippingProvider;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "ldyn.shipping.provider", havingValue = "simulated")
class SimulatedShippingProviderConfiguration {
    @Bean ShippingProvider simulatedShippingProvider() { return new SimulatedShippingProvider(); }
}

final class SimulatedShippingProvider implements ShippingProvider {
    private final ConcurrentHashMap<String, ProviderShipment> shipments = new ConcurrentHashMap<>();

    @Override public String name() { return "simulated"; }

    @Override
    public ProviderShipment createShipment(ShipmentRequest request, String idempotencyKey) {
        String reference = "SPX-SIM-" + request.shipmentId();
        return shipments.computeIfAbsent(reference, key -> new ProviderShipment(
                key, "SPXVN" + request.shipmentId().toString().replace("-", "").substring(0, 12), "CREATED", BigDecimal.ZERO));
    }

    @Override public ProviderShipment refreshStatus(String providerReference) {
        return shipments.getOrDefault(providerReference, new ProviderShipment(providerReference, null, "CREATED", BigDecimal.ZERO));
    }

    @Override public void cancelShipment(String providerReference) { shipments.remove(providerReference); }
}
