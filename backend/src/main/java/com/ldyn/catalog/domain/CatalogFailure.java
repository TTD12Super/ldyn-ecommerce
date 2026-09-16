package com.ldyn.catalog.domain;

/** Fixed public outcomes only: never include submitted values or database details. */
public final class CatalogFailure extends RuntimeException {
    private final int status;
    private final String code;
    private final String field;

    public CatalogFailure(int status, String code, String message) {
        this(status, code, message, null);
    }
    private CatalogFailure(int status, String code, String message, String field) {
        super(message); this.status = status; this.code = code; this.field = field;
    }
    public int status() { return status; }
    public String code() { return code; }
    public String field() { return field; }
    public static CatalogFailure validation(String field) {
        return new CatalogFailure(400, "CATALOG_VALIDATION_FAILED", "Catalog request validation failed", field);
    }
    public static CatalogFailure missing(String kind) {
        return new CatalogFailure(404, kind + "_NOT_FOUND", "Catalog resource was not found");
    }
}
