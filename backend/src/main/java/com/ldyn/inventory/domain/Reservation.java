package com.ldyn.inventory.domain;

import java.time.Instant;
import java.util.UUID;

public record Reservation(UUID id, UUID productId, UUID userId, int quantity, State status,
        Instant createdAt, Instant expiresAt, Instant endedAt) {
    public enum State { ACTIVE, RELEASED, EXPIRED, FINALIZED }
    public boolean expiredAt(Instant now) { return !expiresAt.isAfter(now); }
    public State transition(State requested, Instant now) {
        if (status != State.ACTIVE) return status;
        if (expiredAt(now)) return State.EXPIRED;
        if (requested != State.RELEASED && requested != State.FINALIZED) {
            throw new IllegalArgumentException("Unsupported reservation transition");
        }
        return requested;
    }
}
