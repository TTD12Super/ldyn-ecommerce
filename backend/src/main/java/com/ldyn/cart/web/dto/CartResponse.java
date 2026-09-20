package com.ldyn.cart.web.dto;

import com.ldyn.cart.application.CartService.CartView;
import com.ldyn.catalog.web.dto.PriceResponse;
import java.util.List;

public record CartResponse(List<CartItemResponse> items, PriceResponse total) {
    public static CartResponse from(CartView value) {
        return new CartResponse(value.items().stream().map(CartItemResponse::from).toList(), PriceResponse.vnd(value.total()));
    }
}
