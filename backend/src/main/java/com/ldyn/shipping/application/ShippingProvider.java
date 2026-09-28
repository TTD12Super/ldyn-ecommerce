package com.ldyn.shipping.application;

import java.math.BigDecimal;
import java.util.UUID;

public interface ShippingProvider {
    String name();
    ProviderShipment createShipment(ShipmentRequest request, String idempotencyKey);
    ProviderShipment refreshStatus(String providerReference);
    void cancelShipment(String providerReference);

    record ShipmentRequest(UUID shipmentId, String orderNumber, String recipientName, String phone,
            String provinceCode, String wardCode, String addressLine) { }
    record ProviderShipment(String providerReference, String trackingNumber, String status, BigDecimal carrierCost) { }
}
