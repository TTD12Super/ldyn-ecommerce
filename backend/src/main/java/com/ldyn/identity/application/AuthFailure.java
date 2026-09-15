package com.ldyn.identity.application;

/** Public, fixed messages only; never attach submitted data or underlying SQL errors. */
public final class AuthFailure extends RuntimeException {
    private final int status;
    private final String code;

    public AuthFailure(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
    public int status() { return status; }
    public String code() { return code; }
    public static AuthFailure credentials() {
        return new AuthFailure(401, "INVALID_CREDENTIALS", "Invalid credentials");
    }
    public static AuthFailure challenge() {
        return new AuthFailure(400, "INVALID_CHALLENGE", "Challenge is invalid or expired");
    }
}
