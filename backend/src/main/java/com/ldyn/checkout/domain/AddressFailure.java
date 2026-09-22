package com.ldyn.checkout.domain;

public class AddressFailure extends RuntimeException {
    private final int status;
    private final String code;
    public AddressFailure(String code) { this(400, code); }
    public AddressFailure(int status, String code) { super(code); this.status = status; this.code = code; }
    public int status() { return status; }
    public String code() { return code; }
}
