package com.ldyn.inventory;

import com.ldyn.inventory.domain.Reservation;
import com.ldyn.inventory.domain.Reservation.State;
import com.ldyn.inventory.infrastructure.InventoryProperties;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class ReservationTest {
    private final Instant expiry = Instant.parse("2026-09-20T12:00:00Z");
    private Reservation reservation(State state) {
        return new Reservation(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), 1, state,
                expiry.minusSeconds(60), expiry, state == State.ACTIVE ? null : expiry.minusSeconds(1));
    }
    @Test void expiryBoundaryWinsOverReleaseOrFinalize() {
        var active = reservation(State.ACTIVE);
        assertThat(active.transition(State.FINALIZED, expiry.minusNanos(1))).isEqualTo(State.FINALIZED);
        assertThat(active.transition(State.RELEASED, expiry.minusNanos(1))).isEqualTo(State.RELEASED);
        assertThatThrownBy(() -> active.transition(State.EXPIRED, expiry.minusNanos(1)))
                .isInstanceOf(IllegalArgumentException.class);
        for (var state : new State[]{State.EXPIRED, State.RELEASED, State.FINALIZED}) {
            assertThat(active.transition(state, expiry)).isEqualTo(State.EXPIRED);
            assertThat(active.transition(state, expiry.plusSeconds(1))).isEqualTo(State.EXPIRED);
        }
    }
    @Test void terminalStatesNeverChangeOnRetries() {
        for (var state : new State[]{State.EXPIRED, State.RELEASED, State.FINALIZED}) {
            for (var next : new State[]{State.EXPIRED, State.RELEASED, State.FINALIZED}) {
                assertThat(reservation(state).transition(next, expiry)).isEqualTo(state);
            }
        }
    }
    @Test void expiryConfigurationIsBounded() {
        assertThat(new InventoryProperties(Duration.ofMinutes(15), 100).reservationTtl()).isEqualTo(Duration.ofMinutes(15));
        for (Duration duration : new Duration[]{Duration.ZERO, Duration.ofMillis(1), Duration.ofDays(2)}) {
            assertThatThrownBy(() -> new InventoryProperties(duration, 100)).isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> new InventoryProperties(Duration.ofMinutes(15), 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
