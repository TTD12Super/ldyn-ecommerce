package com.ldyn.identity.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LoginRequest(@NotBlank @Email @Size(max = 320) String email, @NotNull @Size(min = 1, max = 256) String password) {
    public LoginRequest { email = email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT); }
    @Override public String toString() { return "LoginRequest[redacted]"; }
}
