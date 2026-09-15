package com.ldyn.identity.domain;

import java.security.Principal;
import java.util.UUID;

/** Established by a live server-side session; no permissions are assigned in Task 005. */
public record CustomerPrincipal(UUID userId) implements Principal {
    @Override public String getName() { return userId.toString(); }
}
