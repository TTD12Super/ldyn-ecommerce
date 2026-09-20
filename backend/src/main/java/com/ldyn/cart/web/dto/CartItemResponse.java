package com.ldyn.cart.web.dto;

import com.ldyn.cart.application.CartService.CartItem;
import com.ldyn.catalog.web.dto.PriceResponse;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public record CartItemResponse(UUID productId, String sku, String slug, String name, String productStatus,
        PriceResponse price, int quantity, PriceResponse lineTotal, String availability, Map<String,Object> primaryMedia) {
    public static CartItemResponse from(CartItem item) {
        var line = item.line();
        return new CartItemResponse(line.productId(), line.sku(), line.slug(), line.name(), line.status(),
                PriceResponse.vnd(line.price()), line.quantity(), PriceResponse.vnd(item.lineTotal()), line.availability(), item.primaryMedia());
    }
}
