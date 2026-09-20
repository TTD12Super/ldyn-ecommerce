package com.ldyn.cart.application;

import com.ldyn.cart.domain.CartFailure;
import com.ldyn.cart.domain.CartRules;
import com.ldyn.cart.infrastructure.CartRepository;
import com.ldyn.media.application.MediaService;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {
    public record CartItem(CartRepository.Line line, Map<String,Object> primaryMedia, BigDecimal lineTotal) { }
    public record CartView(List<CartItem> items, BigDecimal total) { }
    private final CartRepository repository;
    private final MediaService media;
    private final Clock clock;
    public CartService(CartRepository repository, MediaService media, Clock clock) { this.repository = repository; this.media = media; this.clock = clock; }

    @Transactional(readOnly = true)
    public CartView cart(UUID customer, String locale) { return view(repository.cart(customer, CartRules.locale(locale)), locale); }

    @Transactional
    public CartView add(UUID customer, UUID product, int quantity, String locale) {
        int amount = CartRules.quantity(quantity); String language = CartRules.locale(locale); var now = clock.instant();
        var current = repository.product(product, language, false).orElseThrow(CartFailure::missingProduct);
        if (!"PUBLISHED".equals(current.status()) || !"AVAILABLE".equals(current.availability())) throw CartFailure.unavailable();
        UUID cart = repository.lockCart(customer, now);
        var existing = repository.lineQuantity(cart, product, true);
        int next = existing.map(value -> value + amount).orElse(amount);
        if (next > CartRules.MAX_QUANTITY) throw CartFailure.validation("quantity");
        if (existing.isPresent()) repository.updateLine(cart, product, next, now); else repository.insertLine(cart, product, next, now);
        return view(repository.cart(customer, language), language);
    }

    @Transactional
    public CartView update(UUID customer, UUID product, int quantity, String locale) {
        int amount = CartRules.quantity(quantity); String language = CartRules.locale(locale); var now = clock.instant();
        UUID cart = repository.lockCart(customer, now);
        repository.lineQuantity(cart, product, true).orElseThrow(CartFailure::missingLine);
        repository.product(product, language, false).orElseThrow(CartFailure::missingProduct);
        repository.updateLine(cart, product, amount, now);
        return view(repository.cart(customer, language), language);
    }

    @Transactional
    public CartView remove(UUID customer, UUID product, String locale) { String language = CartRules.locale(locale); repository.removeLine(repository.ensureCart(customer, clock.instant()), product); return view(repository.cart(customer, language), language); }
    @Transactional
    public void clear(UUID customer) { repository.clear(customer); }

    @Transactional(readOnly = true)
    public List<CartItem> wishlist(UUID customer, String locale) { String language = CartRules.locale(locale); return items(repository.wishlist(customer, language), language); }
    @Transactional
    public List<CartItem> addWishlist(UUID customer, UUID product, String locale) {
        String language = CartRules.locale(locale); var current = repository.product(product, language, false).orElseThrow(CartFailure::missingProduct);
        if (!"PUBLISHED".equals(current.status())) throw CartFailure.unavailable();
        repository.addWishlist(customer, product, clock.instant()); return wishlist(customer, language);
    }
    @Transactional
    public List<CartItem> removeWishlist(UUID customer, UUID product, String locale) { repository.removeWishlist(customer, product); return wishlist(customer, CartRules.locale(locale)); }

    private CartView view(List<CartRepository.Line> lines, String locale) {
        var items = items(lines, locale); return new CartView(items, items.stream().map(CartItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add));
    }
    private List<CartItem> items(List<CartRepository.Line> lines, String locale) {
        var ids = lines.stream().filter(line -> "PUBLISHED".equals(line.status())).map(CartRepository.Line::productId).toList();
        Map<UUID,Map<String,Object>> primary = media.primaryMedia(ids, locale);
        return lines.stream().map(line -> new CartItem(line, primary.get(line.productId()), line.price().multiply(BigDecimal.valueOf(line.quantity())))).toList();
    }
}
