package com.ldyn.shipping.application;

import com.ldyn.order.infrastructure.OrderRepository;
import com.ldyn.shipping.domain.ShipmentStatus;
import com.ldyn.shipping.domain.ShippingFailure;
import com.ldyn.shipping.domain.ShippingStatusMapper;
import com.ldyn.shipping.infrastructure.ShippingProperties;
import com.ldyn.shipping.infrastructure.ShippingRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShippingService {
    private final ShippingRepository repository;
    private final OrderRepository orders;
    private final ShippingProvider provider;
    private final ShippingProperties properties;

    public ShippingService(ShippingRepository repository, OrderRepository orders, ShippingProvider provider, ShippingProperties properties) {
        this.repository = repository; this.orders = orders; this.provider = provider; this.properties = properties;
    }

    @Transactional
    public ShippingRepository.Shipment requestForOrder(UUID orderId) {
        var order = orders.byId(orderId).orElseThrow(() -> new ShippingFailure(404, "ORDER_NOT_FOUND"));
        if (order.status() != com.ldyn.order.domain.OrderStatus.READY_TO_SHIP) throw new ShippingFailure(409, "ORDER_NOT_READY_TO_SHIP");
        repository.request(UUID.randomUUID(), orderId, provider.name(), Instant.now());
        return repository.byOrder(orderId).orElseThrow();
    }

    @Transactional
    public int processPending() {
        int processed = 0;
        for (UUID id : repository.pendingIds(properties.batchSize())) {
            var shipment = repository.byIdForUpdate(id).orElseThrow();
            var order = orders.byId(shipment.orderId()).orElseThrow(() -> new ShippingFailure(404, "ORDER_NOT_FOUND"));
            try {
                if (order.status() != com.ldyn.order.domain.OrderStatus.READY_TO_SHIP) throw new ShippingFailure(409, "ORDER_NOT_READY_TO_SHIP");
                var address = order.address();
                var result = provider.createShipment(new ShippingProvider.ShipmentRequest(shipment.id(), order.orderNumber(), address.recipientName(), address.phone(), address.provinceCode(), address.wardCode(), address.addressLine()), shipment.id().toString());
                repository.markCreated(shipment.id(), result.providerReference(), result.trackingNumber(), ShippingStatusMapper.normalize(result.status()), result.carrierCost(), Instant.now());
            } catch (RuntimeException error) {
                repository.recordFailure(shipment.id(), error.getMessage(), Instant.now());
            }
            processed++;
        }
        return processed;
    }

    @Transactional(readOnly = true)
    public ShippingRepository.Shipment customer(UUID customer, UUID orderId) { return repository.byCustomerOrder(customer, orderId).orElseThrow(() -> new ShippingFailure(404, "SHIPMENT_NOT_FOUND")); }
    @Transactional(readOnly = true)
    public ShippingRepository.Shipment admin(UUID orderId) { return repository.byOrder(orderId).orElseThrow(() -> new ShippingFailure(404, "SHIPMENT_NOT_FOUND")); }

    @Transactional
    public ShippingRepository.Shipment retry(UUID orderId) {
        var shipment = repository.byOrder(orderId).orElseThrow(() -> new ShippingFailure(404, "SHIPMENT_NOT_FOUND"));
        if (shipment.status() != ShipmentStatus.NOT_CREATED) throw new ShippingFailure(409, "SHIPMENT_NOT_RETRYABLE");
        repository.retry(shipment.id());
        return repository.byId(shipment.id()).orElseThrow();
    }

    @Transactional
    public ShippingRepository.Shipment refresh(UUID orderId) {
        var shipment = repository.byOrder(orderId).orElseThrow(() -> new ShippingFailure(404, "SHIPMENT_NOT_FOUND"));
        if (shipment.providerReference() == null) throw new ShippingFailure(409, "SHIPMENT_NOT_CREATED");
        try {
            var result = provider.refreshStatus(shipment.providerReference());
            repository.updateStatus(shipment.id(), ShippingStatusMapper.normalize(result.status()), result.providerReference(), result.trackingNumber(), result.carrierCost(), Instant.now());
            return repository.byId(shipment.id()).orElseThrow();
        } catch (RuntimeException error) { throw new ShippingFailure(503, "SHIPPING_PROVIDER_UNAVAILABLE"); }
    }
}
