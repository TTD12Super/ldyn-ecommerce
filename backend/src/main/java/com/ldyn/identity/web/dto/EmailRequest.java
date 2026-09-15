package com.ldyn.identity.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmailRequest(@NotBlank @Email @Size(max = 320) String email) {
    public EmailRequest { email = email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT); }
    @Override public String toString() { return "EmailRequest[redacted]"; }
}
