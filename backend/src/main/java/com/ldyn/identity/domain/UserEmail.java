package com.ldyn.identity.domain;

import java.util.Locale;

/**
 * Canonical user email value used by the persistence foundation.
 *
 * <p>Authentication and delivery behavior belong to later identity tasks. This value
 * only makes the database's unique email invariant deterministic at the entity boundary.
 */
public record UserEmail(String value) {

    public UserEmail {
        value = normalize(value);
    }

    public static String normalize(String rawValue) {
        if (rawValue == null) {
            throw new IllegalArgumentException("Email must not be null");
        }
        String normalized = rawValue.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Email must not be blank");
        }
        if (normalized.length() > 320) {
            throw new IllegalArgumentException("Email must not exceed 320 characters");
        }
        return normalized;
    }
}
