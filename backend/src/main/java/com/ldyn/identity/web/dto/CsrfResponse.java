package com.ldyn.identity.web.dto;

public record CsrfResponse(String headerName, String token) {
    @Override public String toString() { return "CsrfResponse[redacted]"; }
}
