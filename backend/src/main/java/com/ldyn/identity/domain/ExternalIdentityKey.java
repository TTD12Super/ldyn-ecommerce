package com.ldyn.identity.domain;

/** Provider subject is opaque and case-sensitive. It is never replaced with an email address. */
public record ExternalIdentityKey(ExternalProvider provider, String subject) {
    public ExternalIdentityKey {
        if (provider == null || subject == null || subject.isBlank() || subject.length() > 255) {
            throw new IllegalArgumentException("Invalid external identity key");
        }
    }
}
