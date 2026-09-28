package com.ldyn.order.web;

import com.ldyn.identity.domain.CustomerPrincipal;
import com.ldyn.order.application.OrderService;
import com.ldyn.order.web.dto.OrderListResponse;
import com.ldyn.order.web.dto.OrderResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService service;
    public OrderController(OrderService service) { this.service = service; }

    @GetMapping
    public List<OrderListResponse> list(@AuthenticationPrincipal CustomerPrincipal principal) {
        return service.customerList(principal.userId()).stream().map(OrderListResponse::from).toList();
    }

    @GetMapping("/{orderId}")
    public OrderResponse detail(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID orderId) {
        return OrderResponse.from(service.getCustomer(principal.userId(), orderId));
    }
}
