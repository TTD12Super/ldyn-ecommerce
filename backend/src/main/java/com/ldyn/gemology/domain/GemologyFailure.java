package com.ldyn.gemology.domain;

/** Sanitized validation outcome: submitted values are never reflected in errors. */
public final class GemologyFailure extends RuntimeException {
    private final String field;
    public GemologyFailure(String field) { super("Gemology request validation failed"); this.field = field; }
    public String field() { return field; }
}
