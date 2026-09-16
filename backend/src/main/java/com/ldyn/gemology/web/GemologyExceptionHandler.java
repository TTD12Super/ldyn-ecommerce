package com.ldyn.gemology.web;

import com.ldyn.catalog.domain.CatalogFailure;
import com.ldyn.common.error.ApiError;
import com.ldyn.common.web.RequestIdFilter;
import com.ldyn.gemology.domain.GemologyFailure;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(0)
@RestControllerAdvice(basePackageClasses = AdminGemologyController.class)
public class GemologyExceptionHandler {
    @ExceptionHandler(GemologyFailure.class)
    public ResponseEntity<ApiError> invalid(GemologyFailure failure, HttpServletRequest request) {
        return ResponseEntity.badRequest().body(new ApiError("GEMOLOGY_VALIDATION_FAILED", failure.getMessage(),
                RequestIdFilter.getRequestId(request), List.of(new ApiError.FieldError(failure.field(), "Invalid value"))));
    }
    @ExceptionHandler(CatalogFailure.class)
    public ResponseEntity<ApiError> productFailure(CatalogFailure failure, HttpServletRequest request) {
        return ResponseEntity.status(failure.status()).body(ApiError.of(failure.code(), failure.getMessage(), RequestIdFilter.getRequestId(request)));
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> conflict(HttpServletRequest request) {
        return ResponseEntity.status(409).body(ApiError.of("GEMOLOGY_CONFLICT", "Gemology data conflicts with existing data",
                RequestIdFilter.getRequestId(request)));
    }
}
