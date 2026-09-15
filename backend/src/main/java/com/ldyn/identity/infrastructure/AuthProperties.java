package com.ldyn.identity.infrastructure;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("ldyn.auth")
public record AuthProperties(boolean localHttp, Duration sessionTtl, Duration verificationTtl,
        Duration resetTtl, List<String> allowedOrigins, int ipLimit, int accountLimit,
        Duration rateWindow, int maxRateKeys) {
    public AuthProperties {
        if (sessionTtl == null || sessionTtl.isNegative() || sessionTtl.isZero()
                || sessionTtl.compareTo(Duration.ofHours(24)) > 0
                || verificationTtl == null || verificationTtl.isNegative() || verificationTtl.isZero()
                || resetTtl == null || resetTtl.isNegative() || resetTtl.isZero()
                || rateWindow == null || rateWindow.isNegative() || rateWindow.isZero()
                || ipLimit < 1 || accountLimit < 1 || maxRateKeys < 1) {
            throw new IllegalArgumentException("Invalid authentication configuration");
        }
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        for (String origin : allowedOrigins) {
            java.net.URI uri = java.net.URI.create(origin);
            if (uri.getHost() == null || origin.contains("*") || uri.getRawUserInfo() != null
                    || uri.getRawQuery() != null || uri.getRawFragment() != null
                    || (uri.getPath() != null && !uri.getPath().isEmpty())
                    || !("https".equals(uri.getScheme()) || (localHttp && "http".equals(uri.getScheme())
                        && List.of("localhost", "127.0.0.1").contains(uri.getHost())))) {
                throw new IllegalArgumentException("Authentication origins must be explicit HTTPS origins");
            }
        }
    }
    public String sessionCookieName() { return localHttp ? "LDYN_SESSION" : "__Host-LDYN_SESSION"; }
    public String csrfCookieName() { return localHttp ? "LDYN_CSRF" : "__Host-LDYN_CSRF"; }
}
