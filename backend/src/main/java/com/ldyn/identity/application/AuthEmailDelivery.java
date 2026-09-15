package com.ldyn.identity.application;

import com.ldyn.identity.domain.ChallengePurpose;
import java.time.Instant;

/** Implement with a real provider before enabling mail flows. Never log token arguments.
 * Implementations must impose network timeouts and throw on failure. The recipient and
 * purpose come from server state. Token links must use a configured allowlisted UI origin.
 */
public interface AuthEmailDelivery {
    void requireAvailable();
    void send(String recipient, ChallengePurpose purpose, String token, Instant expiresAt);
}
