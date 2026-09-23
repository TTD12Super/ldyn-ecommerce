package com.ldyn.payment.web.dto;
import com.ldyn.catalog.web.dto.PriceResponse;
import com.ldyn.payment.domain.PaymentStatus;
import com.ldyn.payment.infrastructure.PaymentRepository;
import java.time.Instant;
import java.util.UUID;
public record PaymentResponse(UUID id, UUID checkoutId, String status, PriceResponse amount, String currency, String provider,
        String providerReference, String redirectUrl, Instant expiresAt, Instant paidAt) {
    public static PaymentResponse from(PaymentRepository.Payment p) { return new PaymentResponse(p.id(), p.checkoutId(), p.status().name(), PriceResponse.vnd(p.amount()), p.currency(), p.provider(), p.providerReference(), p.redirectUrl(), p.expiresAt(), p.paidAt()); }
}
