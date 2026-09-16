package com.ldyn.catalog.domain;

public enum ProductStatus {
    DRAFT, PUBLISHED, ARCHIVED;

    public boolean publiclyVisible() { return this == PUBLISHED; }
    public void requireEditable() {
        if (this != DRAFT) throw invalid();
    }
    public ProductStatus publish() { requireEditable(); return PUBLISHED; }
    public ProductStatus archive() {
        if (this == ARCHIVED) throw invalid();
        return ARCHIVED;
    }
    private static CatalogFailure invalid() {
        return new CatalogFailure(409, "INVALID_PRODUCT_STATE", "Product operation is not allowed in its current state");
    }
}
