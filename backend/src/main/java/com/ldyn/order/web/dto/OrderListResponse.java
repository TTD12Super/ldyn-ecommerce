package com.ldyn.order.web.dto;

import com.ldyn.catalog.web.dto.PriceResponse;
import com.ldyn.order.infrastructure.OrderRepository;
import java.time.Instant;
import java.util.UUID;

public record OrderListResponse(UUID id, String orderNumber, UUID customerId, String customerEmail, String status,
        PriceResponse total, Instant createdAt, int itemCount) {
    public static OrderListResponse from(OrderRepository.OrderListItem order) {
        return new OrderListResponse(order.id(), order.orderNumber(), order.customerId(), order.customerEmail(), order.status().name(),
                PriceResponse.vnd(order.total()), order.createdAt(), order.itemCount());
    }
}
