package com.ldyn.order.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ldyn.order.domain.OrderFailure;
import com.ldyn.order.domain.OrderRules;
import com.ldyn.order.domain.OrderStatus;
import com.ldyn.order.infrastructure.OrderRepository;
import com.ldyn.shipping.application.ShippingService;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final OrderRepository repository;
    private final ObjectMapper mapper;
    private final ShippingService shipping;

    public OrderService(OrderRepository repository, ObjectMapper mapper, ShippingService shipping) {
        this.repository = repository;
        this.mapper = mapper;
        this.shipping = shipping;
    }

    @Transactional
    public OrderRepository.Order createFromPayment(UUID paymentId, UUID customer, UUID checkoutId) {
        var existing = repository.byPaymentForUpdate(paymentId);
        if (existing.isPresent()) return existing.get();
        var payment = repository.paymentSourceForUpdate(paymentId, customer, checkoutId)
                .orElseThrow(() -> new OrderFailure(404, "PAYMENT_NOT_FOUND"));
        if (!"PAID".equals(payment.paymentStatus()) || payment.providerReference() == null || payment.providerReference().isBlank()) {
            throw new OrderFailure(409, "PAYMENT_NOT_CONFIRMED");
        }
        var items = repository.checkoutItems(checkoutId);
        if (items.isEmpty()) throw new OrderFailure(409, "ORDER_ITEMS_MISSING");
        var address = repository.checkoutAddress(checkoutId);
        var now = repository.now();
        var id = UUID.randomUUID();
        var orderNumber = "LDYN-" + id.toString().replace("-", "").substring(0, 16).toUpperCase();
        try {
            repository.insertOrder(id, orderNumber, payment, OrderStatus.CONFIRMED,
                    items.stream().map(OrderRepository.Item::lineTotal).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add),
                    java.math.BigDecimal.ZERO, payment.amount(), now);
        } catch (DuplicateKeyException duplicate) {
            return repository.byPaymentForUpdate(paymentId).orElseThrow(() -> duplicate);
        }
        items.forEach(item -> repository.insertItem(id, item));
        repository.insertAddress(id, address);
        repository.insertHistory(id, null, OrderStatus.CONFIRMED, "SYSTEM", null, "PAYMENT_COMPLETED", now);
        try {
            repository.insertOrderOutbox(id, mapper.writeValueAsString(java.util.Map.of(
                    "orderId", id, "orderNumber", orderNumber, "paymentId", paymentId, "checkoutId", checkoutId,
                    "customerId", customer, "status", OrderStatus.CONFIRMED.name())), now);
        } catch (JsonProcessingException error) {
            throw new OrderFailure(500, "ORDER_OUTBOX_FAILED");
        }
        return repository.byId(id).orElseThrow();
    }

    @Transactional(readOnly = true)
    public List<OrderRepository.OrderListItem> customerList(UUID customer) { return repository.customerList(customer); }

    @Transactional(readOnly = true)
    public OrderRepository.Order getCustomer(UUID customer, UUID orderId) {
        return repository.byCustomer(customer, orderId).orElseThrow(() -> new OrderFailure(404, "ORDER_NOT_FOUND"));
    }

    @Transactional(readOnly = true)
    public List<OrderRepository.OrderListItem> adminList() { return repository.adminList(); }

    @Transactional(readOnly = true)
    public OrderRepository.Order getAdmin(UUID orderId) {
        return repository.byId(orderId).orElseThrow(() -> new OrderFailure(404, "ORDER_NOT_FOUND"));
    }

    @Transactional
    public OrderRepository.Order transition(UUID orderId, OrderStatus next, UUID admin, String reason) {
        var current = repository.baseForUpdate(orderId).orElseThrow(() -> new OrderFailure(404, "ORDER_NOT_FOUND"));
        OrderRules.requireTransition(current.status(), next);
        var safeReason = reason == null || reason.isBlank() ? null : reason.trim();
        if (safeReason != null && safeReason.length() > 500) throw new OrderFailure(400, "ORDER_REASON_INVALID");
        var now = repository.now();
        repository.updateStatus(orderId, next, now);
        repository.insertHistory(orderId, current.status(), next, "ADMIN", admin, safeReason, now);
        if (next == OrderStatus.READY_TO_SHIP) shipping.requestForOrder(orderId);
        return repository.byId(orderId).orElseThrow();
    }
}
