package com.ldyn.review.web;
import com.ldyn.review.application.ReviewService.ReviewFailure;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.core.Ordered;
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ReviewExceptionHandler {
 @ExceptionHandler(ReviewFailure.class) ResponseEntity<Map<String,String>> handle(ReviewFailure e){return ResponseEntity.status(e.status).body(Map.of("code",e.getMessage(),"message",e.getMessage()));}
}
