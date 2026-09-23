package com.ldyn.payment.infrastructure;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("ldyn.payment")
public record PaymentProperties(String provider, String publicBaseUrl, String simulatedSecret, Duration ttl) {
    public PaymentProperties {
        provider = provider == null || provider.isBlank() ? "disabled" : provider.trim().toLowerCase(java.util.Locale.ROOT);
        publicBaseUrl = publicBaseUrl == null || publicBaseUrl.isBlank() ? "http://127.0.0.1:5173" : publicBaseUrl.trim();
        simulatedSecret = simulatedSecret == null || simulatedSecret.isBlank() ? "local-only-payment-secret" : simulatedSecret;
        ttl = ttl == null ? Duration.ofMinutes(15) : ttl;
        if (!provider.matches("[a-z0-9._-]{2,32}")) throw new IllegalArgumentException("Invalid payment provider");
        URI.create(publicBaseUrl);
        if (ttl.isNegative() || ttl.isZero() || ttl.compareTo(Duration.ofHours(24)) > 0) throw new IllegalArgumentException("Invalid payment TTL");
    }
}
