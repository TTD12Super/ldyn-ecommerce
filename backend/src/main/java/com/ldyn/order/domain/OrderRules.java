package com.ldyn.order.domain;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class OrderRules {
    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
            OrderStatus.PENDING_PAYMENT, EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.PREPARING, OrderStatus.CANCELLED),
            OrderStatus.PREPARING, EnumSet.of(OrderStatus.READY_TO_SHIP, OrderStatus.CANCELLED),
            OrderStatus.READY_TO_SHIP, EnumSet.of(OrderStatus.COMPLETED),
            OrderStatus.COMPLETED, Set.of(),
            OrderStatus.CANCELLED, Set.of());

    private OrderRules() { }

    public static void requireTransition(OrderStatus from, OrderStatus to) {
        if (from == to || !TRANSITIONS.getOrDefault(from, Set.of()).contains(to)) {
            throw new OrderFailure(409, "ORDER_INVALID_STATUS_TRANSITION");
        }
    }
}
