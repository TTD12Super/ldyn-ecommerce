package com.ldyn.identity.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token, @NotNull @Size(max = 256) String newPassword) {
    @Override public String toString() { return "ResetPasswordRequest[redacted]"; }
}
