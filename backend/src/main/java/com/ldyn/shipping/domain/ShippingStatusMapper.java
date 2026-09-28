package com.ldyn.shipping.domain;

import java.util.Locale;

public final class ShippingStatusMapper {
    private ShippingStatusMapper() { }

    public static ShipmentStatus normalize(String providerStatus) {
        if (providerStatus == null || providerStatus.isBlank()) throw new ShippingFailure(502, "SHIPPING_STATUS_INVALID");
        return switch (providerStatus.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_')) {
            case "CREATED", "CREATE_SUCCESS" -> ShipmentStatus.CREATED;
            case "WAITING_PICKUP", "READY_FOR_PICKUP", "PICKUP_PENDING" -> ShipmentStatus.WAITING_PICKUP;
            case "PICKED_UP", "PICKUP_SUCCESS" -> ShipmentStatus.PICKED_UP;
            case "IN_TRANSIT", "DELIVERING" -> ShipmentStatus.IN_TRANSIT;
            case "OUT_FOR_DELIVERY", "DELIVERY_TODAY" -> ShipmentStatus.OUT_FOR_DELIVERY;
            case "DELIVERED", "DELIVERY_SUCCESS" -> ShipmentStatus.DELIVERED;
            case "DELIVERY_FAILED", "DELIVERY_ERROR" -> ShipmentStatus.DELIVERY_FAILED;
            case "RETURNING", "RETURN_IN_PROGRESS" -> ShipmentStatus.RETURNING;
            case "RETURNED", "RETURN_SUCCESS" -> ShipmentStatus.RETURNED;
            default -> throw new ShippingFailure(502, "SHIPPING_STATUS_UNSUPPORTED");
        };
    }
}
