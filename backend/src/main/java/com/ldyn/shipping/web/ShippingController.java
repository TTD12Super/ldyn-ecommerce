package com.ldyn.shipping.web;

import com.ldyn.identity.domain.CustomerPrincipal;
import com.ldyn.shipping.application.ShippingService;
import com.ldyn.shipping.infrastructure.ShippingRepository;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ShippingController {
    private final ShippingService service;
    public ShippingController(ShippingService service) { this.service = service; }

    @GetMapping("/orders/{orderId}/shipment")
    public ShipmentResponse customer(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID orderId) {
        return ShipmentResponse.from(service.customer(principal.userId(), orderId), false);
    }

    @GetMapping("/admin/orders/{orderId}/shipment")
    public ShipmentResponse admin(@PathVariable UUID orderId) { return ShipmentResponse.from(service.admin(orderId), true); }

    @PostMapping("/admin/orders/{orderId}/shipment/retry")
    public ShipmentResponse retry(@PathVariable UUID orderId) { return ShipmentResponse.from(service.retry(orderId), true); }

    @PostMapping("/admin/orders/{orderId}/shipment/refresh")
    public ShipmentResponse refresh(@PathVariable UUID orderId) { return ShipmentResponse.from(service.refresh(orderId), true); }

    public record ShipmentResponse(UUID id, UUID orderId, String provider, String status, String trackingNumber,
            String providerReference, com.ldyn.catalog.web.dto.PriceResponse customerShippingFee,
            com.ldyn.catalog.web.dto.PriceResponse carrierCost, int attemptCount, String lastError,
            java.time.Instant requestedAt, java.time.Instant createdAt, java.time.Instant updatedAt, java.time.Instant deliveredAt) {
        static ShipmentResponse from(ShippingRepository.Shipment value, boolean admin) {
            return new ShipmentResponse(value.id(), value.orderId(), value.provider(), value.status().name(), value.trackingNumber(),
                    admin ? value.providerReference() : null, com.ldyn.catalog.web.dto.PriceResponse.vnd(value.customerShippingFee()),
                    admin && value.carrierCost() != null ? com.ldyn.catalog.web.dto.PriceResponse.vnd(value.carrierCost()) : null,
                    admin ? value.attemptCount() : 0, admin ? value.lastError() : null, value.requestedAt(), value.createdAt(), value.updatedAt(), value.deliveredAt());
        }
    }
}
