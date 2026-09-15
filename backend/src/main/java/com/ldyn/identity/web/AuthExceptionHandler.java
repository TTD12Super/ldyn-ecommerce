package com.ldyn.identity.web;

import com.ldyn.common.error.ApiError;
import com.ldyn.common.web.RequestIdFilter;
import com.ldyn.identity.application.AuthFailure;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(0)
@RestControllerAdvice(basePackageClasses = AuthController.class)
public class AuthExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(AuthExceptionHandler.class);
    @ExceptionHandler(AuthFailure.class)
    public ResponseEntity<ApiError> authFailure(AuthFailure failure, HttpServletRequest request) {
        LOG.info("Customer authentication outcome={}", failure.code());
        return ResponseEntity.status(failure.status())
                .body(ApiError.of(failure.code(), failure.getMessage(), RequestIdFilter.getRequestId(request)));
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> conflict(HttpServletRequest request) {
        return ResponseEntity.status(409).body(ApiError.of("IDENTITY_CONFLICT",
                "Identity request conflicts with existing data", RequestIdFilter.getRequestId(request)));
    }
}
