package com.ldyn.checkout.web.dto;

import com.ldyn.catalog.web.dto.PriceResponse;
import com.ldyn.checkout.infrastructure.CheckoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CheckoutResponse(UUID id, String status, List<ItemResponse> items, PriceResponse subtotal,
        PriceResponse shippingFee, PriceResponse total, Instant reservationExpiresAt, AddressSnapshotResponse shippingAddress) {
    public static CheckoutResponse from(CheckoutRepository.Checkout value) {
        return new CheckoutResponse(value.id(), value.status(), value.items().stream().map(ItemResponse::from).toList(), PriceResponse.vnd(value.subtotal()), PriceResponse.vnd(value.shippingFee()), PriceResponse.vnd(value.total()), value.reservationExpiresAt(), AddressSnapshotResponse.from(value.address()));
    }
    public record ItemResponse(UUID productId, String sku, String name, String slug, int quantity, PriceResponse unitPrice, PriceResponse lineTotal) {
        static ItemResponse from(CheckoutRepository.Item item) { return new ItemResponse(item.productId(), item.sku(), item.name(), item.slug(), item.quantity(), PriceResponse.vnd(item.unitPrice()), PriceResponse.vnd(item.lineTotal())); }
    }
    public record AddressSnapshotResponse(String recipientName, String phone, String provinceCode, String provinceName,
            String wardCode, String wardName, String addressLine, String postalCode, String label) {
        static AddressSnapshotResponse from(CheckoutRepository.AddressSnapshot value) { return new AddressSnapshotResponse(value.recipientName(), value.phone(), value.provinceCode(), value.provinceName(), value.wardCode(), value.wardName(), value.addressLine(), value.postalCode(), value.label()); }
    }
}
