package com.ldyn.cart.web;

import com.ldyn.cart.domain.CartFailure;
import com.ldyn.common.error.ApiError;
import com.ldyn.common.web.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(0)
@RestControllerAdvice(basePackageClasses = CartController.class)
public class CartExceptionHandler {
    @ExceptionHandler(CartFailure.class)
    public ResponseEntity<ApiError> failure(CartFailure failure, HttpServletRequest request) {
        return ResponseEntity.status(failure.status()).body(ApiError.of(failure.code(), failure.getMessage(), RequestIdFilter.getRequestId(request)));
    }
}
