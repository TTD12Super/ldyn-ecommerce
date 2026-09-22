package com.ldyn.checkout.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ldyn.checkout.infrastructure.CheckoutRepository;
import com.ldyn.inventory.application.InventoryService;
import com.ldyn.inventory.infrastructure.InventoryProperties;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CheckoutServiceTest {
    private final CheckoutRepository repository = mock(CheckoutRepository.class);
    private final InventoryService inventory = mock(InventoryService.class);
    private final CheckoutService service = new CheckoutService(repository, inventory, new InventoryProperties(Duration.ofMinutes(15), 100));

    @Test
    void rejectsReuseOfAnIdempotencyKeyForAnotherAddress() {
        UUID customer = UUID.randomUUID();
        UUID address = UUID.randomUUID();
        when(repository.address(customer, address)).thenReturn(Optional.of(address(customer, address)));
        when(repository.byKey(customer, "checkout-key")).thenReturn(Optional.of(new CheckoutRepository.ExistingCheckout(UUID.randomUUID(), UUID.randomUUID())));

        assertThatThrownBy(() -> service.prepare(customer, address, "checkout-key", "vi"))
                .hasMessage("CHECKOUT_IDEMPOTENCY_CONFLICT");
    }

    @Test
    void rejectsAnEmptyCartBeforeCreatingCheckout() {
        UUID customer = UUID.randomUUID();
        UUID addressId = UUID.randomUUID();
        when(repository.address(customer, addressId)).thenReturn(Optional.of(address(customer, addressId)));
        when(repository.byKey(customer, "checkout-key")).thenReturn(Optional.empty());
        when(repository.cartLines(customer, "vi")).thenReturn(java.util.List.of());

        assertThatThrownBy(() -> service.prepare(customer, addressId, "checkout-key", "vi"))
                .hasMessage("CHECKOUT_CART_EMPTY");
    }

    private static CheckoutRepository.Address address(UUID customer, UUID id) {
        var now = java.time.Instant.parse("2026-01-01T00:00:00Z");
        return new CheckoutRepository.Address(id, customer, "Nguyen Van A", "+84901234567", "01", "Ha Noi", "00001", "Ba Dinh", "1 Ly Thuong Kiet", null, null, true, now, now);
    }
}
