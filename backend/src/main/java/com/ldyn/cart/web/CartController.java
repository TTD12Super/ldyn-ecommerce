package com.ldyn.cart.web;

import com.ldyn.cart.application.CartService;
import com.ldyn.cart.domain.CartRules;
import com.ldyn.cart.web.dto.CartResponse;
import com.ldyn.cart.web.dto.AddCartItemRequest;
import com.ldyn.cart.web.dto.QuantityRequest;
import com.ldyn.cart.web.dto.WishlistResponse;
import com.ldyn.identity.domain.CustomerPrincipal;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CartController {
    private final CartService service;
    public CartController(CartService service) { this.service = service; }

    @GetMapping("/cart")
    public CartResponse cart(@AuthenticationPrincipal CustomerPrincipal principal, @RequestParam(defaultValue = "vi") String locale) {
        return CartResponse.from(service.cart(principal.userId(), CartRules.locale(locale)));
    }
    @PostMapping("/cart/items")
    public CartResponse add(@AuthenticationPrincipal CustomerPrincipal principal, @Valid @RequestBody AddCartItemRequest body,
            @RequestParam(defaultValue = "vi") String locale) {
        return CartResponse.from(service.add(principal.userId(), body.productId(), body.quantity(), CartRules.locale(locale)));
    }
    @PutMapping("/cart/items/{productId}")
    public CartResponse update(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID productId,
            @Valid @RequestBody QuantityRequest body, @RequestParam(defaultValue = "vi") String locale) {
        return CartResponse.from(service.update(principal.userId(), productId, body.quantity(), CartRules.locale(locale)));
    }
    @DeleteMapping("/cart/items/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID productId) {
        service.remove(principal.userId(), productId, "vi");
    }
    @DeleteMapping("/cart")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear(@AuthenticationPrincipal CustomerPrincipal principal) { service.clear(principal.userId()); }

    @GetMapping("/wishlist")
    public WishlistResponse wishlist(@AuthenticationPrincipal CustomerPrincipal principal, @RequestParam(defaultValue = "vi") String locale) {
        return WishlistResponse.from(service.wishlist(principal.userId(), CartRules.locale(locale)));
    }
    @PutMapping("/wishlist/items/{productId}")
    public WishlistResponse addWishlist(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID productId,
            @RequestParam(defaultValue = "vi") String locale) {
        return WishlistResponse.from(service.addWishlist(principal.userId(), productId, CartRules.locale(locale)));
    }
    @DeleteMapping("/wishlist/items/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeWishlist(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID productId) {
        service.removeWishlist(principal.userId(), productId, "vi");
    }
}
