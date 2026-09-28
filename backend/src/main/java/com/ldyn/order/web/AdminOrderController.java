package com.ldyn.order.web;

import com.ldyn.identity.domain.CustomerPrincipal;
import com.ldyn.order.application.OrderService;
import com.ldyn.order.web.dto.OrderListResponse;
import com.ldyn.order.web.dto.OrderResponse;
import com.ldyn.order.web.dto.OrderStatusRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {
    private final OrderService service;
    public AdminOrderController(OrderService service) { this.service = service; }

    @GetMapping
    public List<OrderListResponse> list() { return service.adminList().stream().map(OrderListResponse::from).toList(); }

    @GetMapping("/{orderId}")
    public OrderResponse detail(@PathVariable UUID orderId) { return OrderResponse.from(service.getAdmin(orderId)); }

    @PostMapping("/{orderId}/status")
    public OrderResponse transition(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID orderId, @RequestBody OrderStatusRequest body) {
        if (body == null || body.status() == null) throw new com.ldyn.order.domain.OrderFailure(400, "ORDER_STATUS_REQUIRED");
        return OrderResponse.from(service.transition(orderId, body.status(), principal.userId(), body.reason()));
    }
}
