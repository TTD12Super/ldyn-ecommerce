package com.ldyn.common.error;

import java.util.Comparator;
import java.util.List;

import com.ldyn.common.web.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        // Constraint messages can interpolate rejected values; expose only field names.
        List<ApiError.FieldError> fields = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new ApiError.FieldError(error.getField(), "Invalid value"))
                .distinct()
                .sorted(Comparator.comparing(ApiError.FieldError::field))
                .toList();
        ApiError error = new ApiError("VALIDATION_FAILED", "Request validation failed", requestId(request), fields);
        return errorResponse(error, headers, status);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        if (status.is5xxServerError()) {
            return handleExceptionInternal(exception, null, headers, status, request);
        }
        return errorResponse(
                ApiError.of("VALIDATION_FAILED", "Request validation failed", requestId(request)), headers, status);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception,
            Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        ApiError error = switch (status.value()) {
            case 400 -> ApiError.of("BAD_REQUEST", "Request could not be processed", requestId(request));
            case 401 -> ApiError.of("AUTHENTICATION_REQUIRED", "Authentication is required", requestId(request));
            case 403 -> ApiError.of("ACCESS_DENIED", "Access is denied", requestId(request));
            case 404 -> ApiError.of("NOT_FOUND", "Resource was not found", requestId(request));
            case 405 -> ApiError.of("METHOD_NOT_ALLOWED", "Request method is not supported", requestId(request));
            case 406 -> ApiError.of("NOT_ACCEPTABLE", "Requested response format is not supported", requestId(request));
            case 415 -> ApiError.of("UNSUPPORTED_MEDIA_TYPE", "Request content type is not supported", requestId(request));
            case 503 -> ApiError.of("SERVICE_UNAVAILABLE", "Service is temporarily unavailable", requestId(request));
            default -> status.is5xxServerError()
                    ? ApiError.of("INTERNAL_ERROR", "An unexpected error occurred", requestId(request))
                    : ApiError.of("REQUEST_FAILED", "Request could not be processed", requestId(request));
        };
        return errorResponse(error, headers, status);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpectedException(Exception exception, HttpServletRequest request) {
        // Exception messages and stack traces can contain credentials or submitted values.
        LOG.error("Unhandled exception of type {}", exception.getClass().getName());
        ApiError error = ApiError.of(
                "INTERNAL_ERROR", "An unexpected error occurred", RequestIdFilter.getRequestId(request));
        return errorResponse(error, HttpHeaders.EMPTY, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private static String requestId(WebRequest request) {
        return RequestIdFilter.getRequestId(((ServletWebRequest) request).getRequest());
    }

    private static ResponseEntity<Object> errorResponse(ApiError error, HttpHeaders headers, HttpStatusCode status) {
        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.putAll(headers);
        responseHeaders.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(error, responseHeaders, status);
    }
}
