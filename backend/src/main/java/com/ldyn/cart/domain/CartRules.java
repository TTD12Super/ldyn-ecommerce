package com.ldyn.cart.domain;

import java.util.Set;

public final class CartRules {
    public static final int MAX_QUANTITY = 99;
    private CartRules() { }
    public static int quantity(Integer value) {
        if (value == null || value < 1 || value > MAX_QUANTITY) throw CartFailure.validation("quantity");
        return value;
    }
    public static String locale(String value) {
        if (!Set.of("vi", "en").contains(value)) throw CartFailure.validation("locale");
        return value;
    }
}
