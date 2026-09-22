package com.ldyn.checkout.domain;

public class CheckoutFailure extends RuntimeException {
    private final int status;
    private final String code;
    public CheckoutFailure(int status, String code) { super(code); this.status = status; this.code = code; }
    public CheckoutFailure(String code) { this(400, code); }
    public int status() { return status; }
    public String code() { return code; }
}
