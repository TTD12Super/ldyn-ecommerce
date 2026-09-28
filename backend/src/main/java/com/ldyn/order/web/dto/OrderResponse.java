package com.ldyn.order.web.dto;

import com.ldyn.catalog.web.dto.PriceResponse;
import com.ldyn.order.infrastructure.OrderRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(UUID id, String orderNumber, UUID customerId, String customerEmail, UUID checkoutId, UUID paymentId,
        String paymentProvider, String paymentReference, String status, PriceResponse subtotal, PriceResponse shippingFee,
        PriceResponse total, Instant createdAt, Instant updatedAt, Instant confirmedAt, Instant completedAt, Instant cancelledAt,
        List<Item> items, Address address, List<StatusHistory> statusHistory) {
    public static OrderResponse from(OrderRepository.Order order) {
        return new OrderResponse(order.id(), order.orderNumber(), order.customerId(), order.customerEmail(), order.checkoutId(), order.paymentId(),
                order.paymentProvider(), order.paymentReference(), order.status().name(), PriceResponse.vnd(order.subtotal()), PriceResponse.vnd(order.shippingFee()),
                PriceResponse.vnd(order.total()), order.createdAt(), order.updatedAt(), order.confirmedAt(), order.completedAt(), order.cancelledAt(),
                order.items().stream().map(Item::from).toList(), Address.from(order.address()), order.statusHistory().stream().map(StatusHistory::from).toList());
    }
    public record Item(UUID id, UUID productId, int quantity, String sku, String name, String slug, PriceResponse unitPrice, PriceResponse lineTotal) {
        static Item from(OrderRepository.Item item) { return new Item(item.id(), item.productId(), item.quantity(), item.sku(), item.name(), item.slug(), PriceResponse.vnd(item.unitPrice()), PriceResponse.vnd(item.lineTotal())); }
    }
    public record Address(String recipientName, String phone, String provinceCode, String provinceName, String wardCode, String wardName, String addressLine, String postalCode, String label) {
        static Address from(OrderRepository.AddressSnapshot address) { return new Address(address.recipientName(), address.phone(), address.provinceCode(), address.provinceName(), address.wardCode(), address.wardName(), address.addressLine(), address.postalCode(), address.label()); }
    }
    public record StatusHistory(UUID id, String fromStatus, String toStatus, String actorType, UUID actorId, String reason, Instant createdAt) {
        static StatusHistory from(OrderRepository.StatusHistory history) { return new StatusHistory(history.id(), history.fromStatus() == null ? null : history.fromStatus().name(), history.toStatus().name(), history.actorType(), history.actorId(), history.reason(), history.createdAt()); }
    }
}
