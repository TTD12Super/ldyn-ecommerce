package com.ldyn.payment.infrastructure;

import com.ldyn.payment.application.PaymentProvider;
import com.ldyn.payment.domain.PaymentFailure;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PaymentProperties.class)
public class PaymentConfiguration {
    @Bean
    @Profile({"local", "test"})
    @ConditionalOnProperty(name = "ldyn.payment.provider", havingValue = "simulated")
    PaymentProvider simulatedPaymentProvider(PaymentProperties properties) {
        return new SimulatedPaymentProvider(properties);
    }

    @Bean
    @ConditionalOnMissingBean(PaymentProvider.class)
    PaymentProvider unavailablePaymentProvider() {
        return new PaymentProvider() {
            @Override public String name() { return "disabled"; }
            @Override public PaymentInitiation create(UUID id, String reference, BigDecimal amount, String currency, Instant expiresAt) {
                throw new PaymentFailure(503, "PAYMENT_PROVIDER_UNAVAILABLE");
            }
            @Override public ProviderWebhook parse(String payload) { throw new PaymentFailure(400, "PAYMENT_WEBHOOK_UNSUPPORTED_PROVIDER"); }
            @Override public void verify(ProviderWebhook webhook, String payload, String signature) { throw new PaymentFailure(401, "PAYMENT_WEBHOOK_SIGNATURE_INVALID"); }
        };
    }
}
