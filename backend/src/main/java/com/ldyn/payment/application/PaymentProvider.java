package com.ldyn.payment.application;

import com.ldyn.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface PaymentProvider {
    String name();
    PaymentInitiation create(UUID paymentId, String merchantReference, BigDecimal amount, String currency, Instant expiresAt);
    ProviderWebhook parse(String rawPayload);
    void verify(ProviderWebhook webhook, String rawPayload, String signature);

    record PaymentInitiation(String providerReference, String redirectUrl) { }
    record ProviderWebhook(String eventId, String merchantReference, String providerReference,
            BigDecimal amount, String currency, PaymentStatus status) { }
}
