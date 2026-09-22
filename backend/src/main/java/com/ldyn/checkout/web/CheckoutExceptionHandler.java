package com.ldyn.checkout.web;

import com.ldyn.checkout.domain.AddressFailure;
import com.ldyn.checkout.domain.CheckoutFailure;
import com.ldyn.common.error.ApiError;
import com.ldyn.common.web.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(0)
@RestControllerAdvice(basePackageClasses = CheckoutController.class)
public class CheckoutExceptionHandler {
    @ExceptionHandler(AddressFailure.class)
    public ResponseEntity<ApiError> address(AddressFailure failure, HttpServletRequest request) {
        return ResponseEntity.status(failure.status()).body(ApiError.of(failure.code(), "Address could not be processed", RequestIdFilter.getRequestId(request)));
    }
    @ExceptionHandler(CheckoutFailure.class)
    public ResponseEntity<ApiError> checkout(CheckoutFailure failure, HttpServletRequest request) {
        return ResponseEntity.status(failure.status()).body(ApiError.of(failure.code(), "Checkout could not be prepared", RequestIdFilter.getRequestId(request)));
    }
}
