package com.ldyn.order.domain;

public enum OrderStatus {
    PENDING_PAYMENT,
    CONFIRMED,
    PREPARING,
    READY_TO_SHIP,
    COMPLETED,
    CANCELLED
}
