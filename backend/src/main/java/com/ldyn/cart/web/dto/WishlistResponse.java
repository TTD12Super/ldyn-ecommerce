package com.ldyn.cart.web.dto;

import com.ldyn.cart.application.CartService.CartItem;
import java.util.List;

public record WishlistResponse(List<CartItemResponse> items) {
    public static WishlistResponse from(List<CartItem> items) { return new WishlistResponse(items.stream().map(CartItemResponse::from).toList()); }
}
