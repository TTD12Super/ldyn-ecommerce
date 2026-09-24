package com.ldyn.order.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderRulesTest {
    @Test
    void allowsTheOperationalLifecycle() {
        OrderRules.requireTransition(OrderStatus.CONFIRMED, OrderStatus.PREPARING);
        OrderRules.requireTransition(OrderStatus.PREPARING, OrderStatus.READY_TO_SHIP);
        OrderRules.requireTransition(OrderStatus.READY_TO_SHIP, OrderStatus.COMPLETED);
    }

    @Test
    void rejectsSkippingOrReopeningAClosedOrder() {
        assertThatThrownBy(() -> OrderRules.requireTransition(OrderStatus.CONFIRMED, OrderStatus.READY_TO_SHIP))
                .isInstanceOf(OrderFailure.class).hasMessage("ORDER_INVALID_STATUS_TRANSITION");
        assertThatThrownBy(() -> OrderRules.requireTransition(OrderStatus.COMPLETED, OrderStatus.PREPARING))
                .isInstanceOf(OrderFailure.class).hasMessage("ORDER_INVALID_STATUS_TRANSITION");
    }
}
