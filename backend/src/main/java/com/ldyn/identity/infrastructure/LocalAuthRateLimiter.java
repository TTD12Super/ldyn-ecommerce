package com.ldyn.identity.infrastructure;

import com.ldyn.identity.application.AuthFailure;
import com.ldyn.identity.application.AuthRateLimiter;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** Bounded, expiring per-process counters. Forwarded client-IP headers are deliberately ignored. */
public final class LocalAuthRateLimiter implements AuthRateLimiter {
    private record Counter(int attempts, Instant expires) { }
    private final Map<String, Counter> counters = new HashMap<>();
    private final AuthProperties properties;
    private final TokenSecrets secrets;
    private final Clock clock;

    public LocalAuthRateLimiter(AuthProperties properties, TokenSecrets secrets, Clock clock) {
        this.properties = properties;
        this.secrets = secrets;
        this.clock = clock;
    }
    @Override public synchronized void check(String operation, String remoteAddress, String account) {
        Instant now = clock.instant();
        counters.entrySet().removeIf(entry -> !entry.getValue().expires().isAfter(now));
        take(operation + ":ip:" + secrets.hash(remoteAddress), properties.ipLimit(), now);
        if (account != null) take(operation + ":account:" + secrets.hash(account), properties.accountLimit(), now);
    }
    private void take(String key, int limit, Instant now) {
        Counter previous = counters.get(key);
        if (previous == null) {
            if (counters.size() >= properties.maxRateKeys()) throw limited();
            counters.put(key, new Counter(1, now.plus(properties.rateWindow())));
        } else {
            if (previous.attempts() >= limit) throw limited();
            counters.put(key, new Counter(previous.attempts() + 1, previous.expires()));
        }
    }
    private AuthFailure limited() {
        return new AuthFailure(429, "RATE_LIMITED", "Too many attempts; try again later");
    }
}
