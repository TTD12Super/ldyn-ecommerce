package com.ldyn.payment.domain;

public class PaymentFailure extends RuntimeException {
    private final int status;
    private final String code;

    public PaymentFailure(int status, String code) { super(code); this.status = status; this.code = code; }
    public PaymentFailure(String code) { this(400, code); }
    public int status() { return status; }
    public String code() { return code; }
}
