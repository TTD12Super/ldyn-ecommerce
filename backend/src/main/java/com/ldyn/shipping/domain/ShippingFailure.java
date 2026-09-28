package com.ldyn.shipping.domain;

public final class ShippingFailure extends RuntimeException {
    private final int status;
    private final String code;

    public ShippingFailure(int status, String code) {
        super(code);
        this.status = status;
        this.code = code;
    }

    public ShippingFailure(String code) { this(400, code); }
    public int status() { return status; }
    public String code() { return code; }
}
