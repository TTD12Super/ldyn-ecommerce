package com.ldyn.shipping.domain;

public enum ShipmentStatus {
    NOT_CREATED,
    CREATED,
    WAITING_PICKUP,
    PICKED_UP,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    DELIVERY_FAILED,
    RETURNING,
    RETURNED
}
