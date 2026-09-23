package com.ldyn.payment.web;
import com.ldyn.identity.domain.CustomerPrincipal;
import com.ldyn.payment.application.PaymentService;
import com.ldyn.payment.web.dto.PaymentCreateRequest;
import com.ldyn.payment.web.dto.PaymentResponse;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1")
public class PaymentController {
    private final PaymentService service;
    public PaymentController(PaymentService service) { this.service = service; }
    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse create(@AuthenticationPrincipal CustomerPrincipal principal, @RequestHeader("Idempotency-Key") String key, @RequestBody PaymentCreateRequest body) {
        return PaymentResponse.from(service.create(principal.userId(), body == null ? null : body.checkoutId(), key));
    }
    @GetMapping("/payments/{paymentId}")
    public PaymentResponse get(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID paymentId) { return PaymentResponse.from(service.get(principal.userId(), paymentId)); }
    @PostMapping("/payments/webhook")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void webhook(@RequestHeader("X-Payment-Provider") String provider, @RequestHeader(value = "X-Payment-Signature", required = false) String signature, @RequestBody String payload) { service.webhook(provider, signature, payload); }
}
