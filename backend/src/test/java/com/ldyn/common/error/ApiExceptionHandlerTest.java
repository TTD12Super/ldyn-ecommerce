package com.ldyn.common.error;

import java.lang.reflect.Method;
import java.util.List;

import com.ldyn.common.web.RequestIdFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.assertj.core.api.Assertions.assertThat;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @BeforeEach
    void setRequestId() {
        request.setAttribute(RequestIdFilter.ATTRIBUTE_NAME, "contract-request");
    }

    @Test
    void validationReturnsFieldNamesWithoutRejectedValuesOrInterpolatedMessages() throws Exception {
        var bindingResult = new BeanPropertyBindingResult(new Object(), "body");
        bindingResult.addError(new FieldError(
                "body", "name", "private-value", false, null, null, "Rejected private-value"));
        bindingResult.addError(new FieldError(
                "body", "name", "private-value", false, null, null, "Another private-value"));
        Method method = ApiExceptionHandlerTest.class.getDeclaredMethod("requestBody", Object.class);
        var exception = new MethodArgumentNotValidException(new MethodParameter(method, 0), bindingResult);

        ResponseEntity<Object> response = handler.handleException(exception, new ServletWebRequest(request));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
        assertThat(response.getBody()).isEqualTo(new ApiError(
                "VALIDATION_FAILED", "Request validation failed", "contract-request",
                List.of(new ApiError.FieldError("name", "Invalid value"))));
        assertThat(response.getBody().toString()).doesNotContain("private-value");
    }

    @Test
    void malformedInputReturnsSanitizedBadRequest() throws Exception {
        var exception = new HttpMessageNotReadableException(
                "Internal parser detail: private-value", new MockHttpInputMessage(new byte[0]));

        ResponseEntity<Object> response = handler.handleException(exception, new ServletWebRequest(request));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEqualTo(ApiError.of(
                "BAD_REQUEST", "Request could not be processed", "contract-request"));
    }

    @Test
    void methodMismatchKeepsAllowHeaderAndStableEnvelope() throws Exception {
        var exception = new HttpRequestMethodNotSupportedException("POST", List.of("GET"));

        ResponseEntity<Object> response = handler.handleException(exception, new ServletWebRequest(request));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getHeaders().getAllow()).containsExactly(HttpMethod.GET);
        assertThat(response.getBody()).isEqualTo(ApiError.of(
                "METHOD_NOT_ALLOWED", "Request method is not supported", "contract-request"));
    }

    @Test
    void missingResourceDoesNotExposeItsInternalPath() throws Exception {
        var exception = new NoResourceFoundException(HttpMethod.GET, "/private/path");

        ResponseEntity<Object> response = handler.handleException(exception, new ServletWebRequest(request));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isEqualTo(ApiError.of(
                "NOT_FOUND", "Resource was not found", "contract-request"));
    }

    @Test
    void unexpectedExceptionDoesNotExposeImplementationDetails() {
        var exception = new IllegalStateException("SQL detail and password=private-value");

        ResponseEntity<Object> response = handler.handleUnexpectedException(exception, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isEqualTo(ApiError.of(
                "INTERNAL_ERROR", "An unexpected error occurred", "contract-request"));
    }

    private void requestBody(Object body) {
    }
}
