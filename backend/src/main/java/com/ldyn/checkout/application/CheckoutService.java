package com.ldyn.checkout.application;

import com.ldyn.checkout.domain.AddressFailure;
import com.ldyn.checkout.domain.AddressRules;
import com.ldyn.checkout.domain.CheckoutFailure;
import com.ldyn.checkout.infrastructure.CheckoutRepository;
import com.ldyn.inventory.application.InventoryService;
import com.ldyn.inventory.domain.InventoryFailure;
import com.ldyn.inventory.infrastructure.InventoryProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckoutService {
    private static final Pattern IDEMPOTENCY_KEY = Pattern.compile("[A-Za-z0-9._:-]{8,128}");
    private final CheckoutRepository repository;
    private final InventoryService inventory;
    private final InventoryProperties inventoryProperties;

    public CheckoutService(CheckoutRepository repository, InventoryService inventory, InventoryProperties inventoryProperties) {
        this.repository = repository; this.inventory = inventory; this.inventoryProperties = inventoryProperties;
    }

    @Transactional(readOnly = true)
    public List<CheckoutRepository.Address> addresses(UUID customer) { return repository.addresses(customer); }

    @Transactional
    public CheckoutRepository.Address createAddress(UUID customer, AddressInput input) {
        var normalized = normalize(input);
        UUID id;
        try {
            id = repository.createAddress(customer, normalized, repository.now());
        } catch (DuplicateKeyException conflict) {
            throw new AddressFailure(409, "ADDRESS_DEFAULT_CONFLICT");
        }
        return repository.address(customer, id).orElseThrow();
    }

    @Transactional
    public CheckoutRepository.Address updateAddress(UUID customer, UUID id, AddressInput input) {
        try {
            repository.updateAddress(customer, id, normalize(input), repository.now());
        } catch (DuplicateKeyException conflict) {
            throw new AddressFailure(409, "ADDRESS_DEFAULT_CONFLICT");
        }
        return repository.address(customer, id).orElseThrow();
    }

    @Transactional
    public void deleteAddress(UUID customer, UUID id) { repository.deleteAddress(customer, id); }

    @Transactional
    public CheckoutRepository.Checkout prepare(UUID customer, UUID addressId, String key, String locale) {
        if (key == null || !IDEMPOTENCY_KEY.matcher(key).matches()) throw new CheckoutFailure(400, "CHECKOUT_IDEMPOTENCY_KEY_INVALID");
        var address = repository.address(customer, addressId).orElseThrow(() -> new CheckoutFailure(404, "ADDRESS_NOT_FOUND"));
        var existing = repository.byKey(customer, key);
        if (existing.isPresent()) {
            if (!addressId.equals(existing.get().addressId())) throw new CheckoutFailure(409, "CHECKOUT_IDEMPOTENCY_CONFLICT");
            return get(customer, existing.get().id());
        }
        var lines = repository.cartLines(customer, locale == null || locale.equals("en") ? "en" : "vi");
        if (lines.isEmpty()) throw new CheckoutFailure(400, "CHECKOUT_CART_EMPTY");
        if (lines.stream().anyMatch(line -> !"PUBLISHED".equals(line.status()) || line.quantity() < 1)) {
            throw new CheckoutFailure(409, "CHECKOUT_ITEM_UNAVAILABLE");
        }
        BigDecimal subtotal = lines.stream().map(line -> line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Instant now = repository.now();
        Instant expires = now.plus(inventoryProperties.reservationTtl());
        UUID checkoutId = UUID.randomUUID();
        if (!repository.insertCheckout(checkoutId, customer, addressId, "READY", subtotal, BigDecimal.ZERO, subtotal, expires, key, now)) {
            var retry = repository.byKey(customer, key).orElseThrow(() -> new CheckoutFailure(409, "CHECKOUT_IDEMPOTENCY_CONFLICT"));
            if (!addressId.equals(retry.addressId())) throw new CheckoutFailure(409, "CHECKOUT_IDEMPOTENCY_CONFLICT");
            return get(customer, retry.id());
        }
        repository.insertSnapshot(checkoutId, snapshot(address));
        for (var line : lines) {
            try {
                inventory.reserveForCheckout(UUID.randomUUID(), checkoutId, line.productId(), customer, line.quantity(), expires);
            } catch (InventoryFailure failure) {
                throw new CheckoutFailure(409, "CHECKOUT_RESERVATION_FAILED");
            }
            repository.insertItem(checkoutId, line, line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())));
        }
        return get(customer, checkoutId);
    }

    @Transactional
    public CheckoutRepository.Checkout get(UUID customer, UUID checkoutId) {
        var checkout = repository.checkout(customer, checkoutId).orElseThrow(() -> new CheckoutFailure(404, "CHECKOUT_NOT_FOUND"));
        if ("READY".equals(checkout.status()) && !checkout.reservationExpiresAt().isAfter(repository.now())) {
            repository.expireCheckout(customer, checkoutId, repository.now());
            return repository.checkout(customer, checkoutId).orElseThrow();
        }
        return checkout;
    }

    private static CheckoutRepository.AddressInput normalize(AddressInput input) {
        if (input == null) throw new AddressFailure("ADDRESS_INVALID");
        return new CheckoutRepository.AddressInput(
                AddressRules.text(input.recipientName(), "recipientName", 160), AddressRules.phone(input.phone()),
                AddressRules.code(input.provinceCode()), AddressRules.text(input.provinceName(), "provinceName", 160),
                AddressRules.code(input.wardCode()), AddressRules.text(input.wardName(), "wardName", 160),
                AddressRules.text(input.addressLine(), "addressLine", 300), optional(input.postalCode(), 16), optional(input.label(), 80), input.defaultAddress());
    }
    private static String optional(String value, int max) { return value == null || value.isBlank() ? null : AddressRules.text(value, "optional", max); }
    private static CheckoutRepository.AddressSnapshot snapshot(CheckoutRepository.Address address) {
        return new CheckoutRepository.AddressSnapshot(address.recipientName(), address.phone(), address.provinceCode(), address.provinceName(), address.wardCode(), address.wardName(), address.addressLine(), address.postalCode(), address.label());
    }

    public record AddressInput(String recipientName, String phone, String provinceCode, String provinceName,
            String wardCode, String wardName, String addressLine, String postalCode, String label, boolean defaultAddress) { }
}
