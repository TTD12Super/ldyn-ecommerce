package com.ldyn.cart.domain;

/** Sanitized customer shopping-intent outcomes. */
public final class CartFailure extends RuntimeException {
    private final int status;
    private final String code;
    public CartFailure(int status, String code, String message) { super(message); this.status = status; this.code = code; }
    public int status() { return status; }
    public String code() { return code; }
    public static CartFailure validation(String field) { return new CartFailure(400, "CART_VALIDATION_FAILED", "Cart request validation failed"); }
    public static CartFailure missingProduct() { return new CartFailure(404, "PRODUCT_NOT_FOUND", "Product was not found"); }
    public static CartFailure unavailable() { return new CartFailure(409, "PRODUCT_UNAVAILABLE", "Product is not currently available"); }
    public static CartFailure missingLine() { return new CartFailure(404, "CART_ITEM_NOT_FOUND", "Cart item was not found"); }
    public static CartFailure conflict() { return new CartFailure(409, "CART_CONFLICT", "Shopping intent conflicts with current data"); }
}
