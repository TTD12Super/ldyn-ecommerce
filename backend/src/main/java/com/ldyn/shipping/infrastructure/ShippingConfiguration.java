package com.ldyn.shipping.infrastructure;

import com.ldyn.shipping.application.ShippingProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ShippingProperties.class)
public class ShippingConfiguration {
    @Bean
    @ConditionalOnMissingBean(ShippingProvider.class)
    @ConditionalOnProperty(name = "ldyn.shipping.provider", havingValue = "disabled", matchIfMissing = true)
    ShippingProvider unavailableProvider(ShippingProperties properties) {
        return new ShippingProvider() {
            @Override public String name() { return properties.provider(); }
            @Override public ProviderShipment createShipment(ShipmentRequest request, String idempotencyKey) {
                throw new IllegalStateException("Shipping provider is not configured");
            }
            @Override public ProviderShipment refreshStatus(String providerReference) {
                throw new IllegalStateException("Shipping provider is not configured");
            }
            @Override public void cancelShipment(String providerReference) {
                throw new IllegalStateException("Shipping provider is not configured");
            }
        };
    }
}
