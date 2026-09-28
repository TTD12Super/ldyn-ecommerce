package com.ldyn.shipping.web;

import com.ldyn.common.error.ApiError;
import com.ldyn.common.web.RequestIdFilter;
import com.ldyn.shipping.domain.ShippingFailure;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Order(0)
@RestControllerAdvice(basePackageClasses = ShippingController.class)
public class ShippingExceptionHandler {
    @ExceptionHandler(ShippingFailure.class)
    public ResponseEntity<ApiError> shipping(ShippingFailure failure, HttpServletRequest request) {
        return ResponseEntity.status(failure.status()).body(ApiError.of(failure.code(), "Shipping could not be processed", RequestIdFilter.getRequestId(request)));
    }
}
