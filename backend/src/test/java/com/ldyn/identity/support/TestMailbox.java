package com.ldyn.identity.support;

import com.ldyn.identity.application.AuthEmailDelivery;
import com.ldyn.identity.application.AuthFailure;
import com.ldyn.identity.domain.ChallengePurpose;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory test double only; never packaged or exposed through an HTTP route. */
public final class TestMailbox implements AuthEmailDelivery {
    private final ConcurrentHashMap<String, String> tokens = new ConcurrentHashMap<>();
    private volatile boolean available = true;
    public void reset() { tokens.clear(); available = true; }
    public void unavailable() { available = false; }
    @Override public void requireAvailable() {
        if (!available) throw new AuthFailure(503, "EMAIL_DELIVERY_UNAVAILABLE", "Email delivery is unavailable");
    }
    @Override public void send(String email, ChallengePurpose purpose, String token, Instant expires) {
        requireAvailable();
        tokens.put(email + ":" + purpose, token);
    }
    public String token(String email, ChallengePurpose purpose) { return tokens.get(email + ":" + purpose); }
}
