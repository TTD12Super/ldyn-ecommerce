package com.ldyn.order.web;

import com.ldyn.common.error.ApiError;
import com.ldyn.common.web.RequestIdFilter;
import com.ldyn.order.domain.OrderFailure;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(0)
@RestControllerAdvice(basePackageClasses = {OrderController.class, AdminOrderController.class})
public class OrderExceptionHandler {
    @ExceptionHandler(OrderFailure.class)
    public ResponseEntity<ApiError> order(OrderFailure failure, HttpServletRequest request) {
        return ResponseEntity.status(failure.status()).body(ApiError.of(failure.code(), "Order could not be processed", RequestIdFilter.getRequestId(request)));
    }
}
