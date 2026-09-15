package com.ldyn.identity.application;

/** Replace with shared Redis/gateway enforcement when running multiple application instances. */
public interface AuthRateLimiter {
    void check(String operation, String remoteAddress, String normalizedAccount);
}
