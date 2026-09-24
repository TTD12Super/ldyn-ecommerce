package com.ldyn.order.web.dto;

import com.ldyn.order.domain.OrderStatus;

public record OrderStatusRequest(OrderStatus status, String reason) { }
