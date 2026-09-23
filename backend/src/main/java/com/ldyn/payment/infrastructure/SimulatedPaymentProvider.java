package com.ldyn.payment.infrastructure;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ldyn.payment.application.PaymentProvider;
import com.ldyn.payment.domain.PaymentFailure;
import com.ldyn.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

final class SimulatedPaymentProvider implements PaymentProvider {
    private final PaymentProperties properties;
    private final ObjectMapper mapper = new ObjectMapper();
    SimulatedPaymentProvider(PaymentProperties properties) { this.properties = properties; }
    @Override public String name() { return "simulated"; }
    @Override public PaymentInitiation create(UUID paymentId, String merchantReference, BigDecimal amount, String currency, java.time.Instant expiresAt) {
        return new PaymentInitiation("SIM-" + paymentId, properties.publicBaseUrl() + "/payment-return?paymentId=" + paymentId);
    }
    @Override public ProviderWebhook parse(String rawPayload) {
        try {
            JsonNode n = mapper.readTree(rawPayload);
            return new ProviderWebhook(text(n,"eventId"), text(n,"merchantReference"), text(n,"providerReference"),
                    n.path("amount").decimalValue(), text(n,"currency"), PaymentStatus.valueOf(text(n,"status")));
        } catch (Exception e) { throw new PaymentFailure(400, "PAYMENT_WEBHOOK_INVALID"); }
    }
    @Override public void verify(ProviderWebhook webhook, String rawPayload, String signature) {
        String candidate = signature != null && signature.startsWith("sha256=") ? signature.substring(7) : signature;
        if (candidate == null || !candidate.matches("[0-9a-fA-F]{64}") || !MessageDigest.isEqual(signatureFor(properties.simulatedSecret(), rawPayload).getBytes(StandardCharsets.US_ASCII), candidate.toLowerCase(java.util.Locale.ROOT).getBytes(StandardCharsets.US_ASCII))) {
            throw new PaymentFailure(401, "PAYMENT_WEBHOOK_SIGNATURE_INVALID");
        }
    }
    static String signatureFor(String secret, String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
    private static String text(JsonNode n, String field) {
        String value = n.path(field).asText(null); if (value == null || value.isBlank()) throw new IllegalArgumentException(field); return value;
    }
}
