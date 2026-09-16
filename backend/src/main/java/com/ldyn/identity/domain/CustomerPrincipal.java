package com.ldyn.identity.domain;

import java.security.Principal;
import java.util.UUID;

/** Established by a live server-side session; current roles are loaded per request. */
public record CustomerPrincipal(UUID userId) implements Principal {
    @Override public String getName() { return userId.toString(); }
}
