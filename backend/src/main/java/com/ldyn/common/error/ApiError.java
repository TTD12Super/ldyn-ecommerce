package com.ldyn.common.error;

import java.util.List;

public record ApiError(String code, String message, String requestId, List<FieldError> fieldErrors) {

    public ApiError {
        fieldErrors = List.copyOf(fieldErrors);
    }

    public static ApiError of(String code, String message, String requestId) {
        return new ApiError(code, message, requestId, List.of());
    }

    public record FieldError(String field, String message) {
    }
}
