package com.ldyn.payment.web;
import com.ldyn.common.error.ApiError;
import com.ldyn.common.web.RequestIdFilter;
import com.ldyn.payment.domain.PaymentFailure;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@Order(0)
@RestControllerAdvice(basePackageClasses = PaymentController.class)
public class PaymentExceptionHandler {
    @ExceptionHandler(PaymentFailure.class)
    public ResponseEntity<ApiError> payment(PaymentFailure failure, HttpServletRequest request) { return ResponseEntity.status(failure.status()).body(ApiError.of(failure.code(), "Payment could not be processed", RequestIdFilter.getRequestId(request))); }
}
