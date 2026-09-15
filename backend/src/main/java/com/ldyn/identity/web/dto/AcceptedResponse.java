package com.ldyn.identity.web.dto;

public record AcceptedResponse(String message) {
    public static AcceptedResponse generic() {
        return new AcceptedResponse("If the account is eligible, instructions will be sent");
    }
}
