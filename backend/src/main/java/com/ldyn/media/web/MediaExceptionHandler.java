package com.ldyn.media.web;

import com.ldyn.common.error.ApiError;
import com.ldyn.common.web.RequestIdFilter;
import com.ldyn.media.domain.MediaFailure;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;

@Order(0)
@RestControllerAdvice(basePackageClasses = {MediaController.class, com.ldyn.certificate.web.CertificateController.class})
public class MediaExceptionHandler {
    @ExceptionHandler(MediaFailure.class)
    ResponseEntity<ApiError> failure(MediaFailure error,HttpServletRequest request) { return ResponseEntity.status(error.status()).body(ApiError.of(error.code(),error.getMessage(),RequestIdFilter.getRequestId(request))); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> conflict(HttpServletRequest request) { return ResponseEntity.status(409).body(ApiError.of("MEDIA_CONFLICT","Media state conflicts with this operation",RequestIdFilter.getRequestId(request))); }
}
