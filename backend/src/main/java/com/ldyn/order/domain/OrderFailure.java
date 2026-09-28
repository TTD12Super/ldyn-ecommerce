package com.ldyn.order.domain;

public final class OrderFailure extends RuntimeException {
    private final int status;
    private final String code;

    public OrderFailure(int status, String code) {
        super(code);
        this.status = status;
        this.code = code;
    }

    public OrderFailure(String code) { this(400, code); }

    public int status() { return status; }
    public String code() { return code; }
}
