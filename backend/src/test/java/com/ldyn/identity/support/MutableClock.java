package com.ldyn.identity.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

public final class MutableClock extends Clock {
    private Instant now = Instant.parse("2026-09-15T09:00:00Z");
    public synchronized void reset() { now = Instant.parse("2026-09-15T09:00:00Z"); }
    public synchronized void advance(Duration amount) { now = now.plus(amount); }
    @Override public synchronized Instant instant() { return now; }
    @Override public ZoneId getZone() { return ZoneOffset.UTC; }
    @Override public Clock withZone(ZoneId zone) { return Clock.fixed(instant(), zone); }
}
