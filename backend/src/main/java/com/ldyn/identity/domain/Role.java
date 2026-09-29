package com.ldyn.identity.domain;

import org.springframework.security.core.authority.SimpleGrantedAuthority;

public enum Role {
    USER, ADMIN, FINANCE;

    public SimpleGrantedAuthority authority() { return new SimpleGrantedAuthority("ROLE_" + name()); }
}
