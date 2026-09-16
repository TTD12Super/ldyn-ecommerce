package com.ldyn.catalog.web;

import com.ldyn.catalog.domain.CatalogFailure;
import com.ldyn.common.error.ApiError;
import com.ldyn.common.web.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(0)
@RestControllerAdvice(basePackageClasses = CatalogController.class)
public class CatalogExceptionHandler {
    @ExceptionHandler(CatalogFailure.class)
    public ResponseEntity<ApiError> catalogFailure(CatalogFailure failure, HttpServletRequest request) {
        List<ApiError.FieldError> fields = failure.field() == null ? List.of()
                : List.of(new ApiError.FieldError(failure.field(), "Invalid value"));
        return ResponseEntity.status(failure.status()).body(new ApiError(failure.code(), failure.getMessage(),
                RequestIdFilter.getRequestId(request), fields));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> integrityConflict(HttpServletRequest request) {
        return ResponseEntity.status(409).body(ApiError.of("CATALOG_CONFLICT",
                "Catalog data conflicts with existing data", RequestIdFilter.getRequestId(request)));
    }
}
