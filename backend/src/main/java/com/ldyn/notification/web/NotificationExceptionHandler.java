package com.ldyn.notification.web;

import com.ldyn.notification.application.NotificationService;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.http.ResponseEntity;
import java.util.Map;

@RestControllerAdvice
public class NotificationExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> invalid(IllegalArgumentException error) { return ResponseEntity.badRequest().body(Map.of("code", "NOTIFICATION_INVALID", "message", "Notification request is invalid")); }
}
