package com.ldyn.payment.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ldyn.inventory.application.InventoryService;
import com.ldyn.order.application.OrderService;
import com.ldyn.payment.domain.PaymentFailure;
import com.ldyn.payment.domain.PaymentStatus;
import com.ldyn.payment.infrastructure.PaymentRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9._:-]{8,128}");
    private final PaymentRepository repository;
    private final PaymentProvider provider;
    private final InventoryService inventory;
    private final ObjectMapper mapper;
    private final TransactionTemplate transactions;
    private final OrderService orders;
    private final Clock clock = Clock.systemUTC();

    public PaymentService(PaymentRepository repository, PaymentProvider provider, InventoryService inventory, ObjectMapper mapper, PlatformTransactionManager tx, OrderService orders) {
        this.repository = repository; this.provider = provider; this.inventory = inventory; this.mapper = mapper; this.transactions = new TransactionTemplate(tx); this.orders = orders;
    }

    @Transactional
    public PaymentRepository.Payment create(UUID customer, UUID checkoutId, String idempotencyKey) {
        if (idempotencyKey == null || !KEY.matcher(idempotencyKey).matches()) throw new PaymentFailure(400, "PAYMENT_IDEMPOTENCY_KEY_INVALID");
        var existing = repository.byIdempotency(customer, idempotencyKey);
        if (existing.isPresent()) {
            if (!existing.get().checkoutId().equals(checkoutId)) throw new PaymentFailure(409, "PAYMENT_IDEMPOTENCY_CONFLICT");
            return existing.get();
        }
        var checkout = repository.checkoutForUpdate(customer, checkoutId).orElseThrow(() -> new PaymentFailure(404, "CHECKOUT_NOT_FOUND"));
        if (!"READY".equals(checkout.status())) throw new PaymentFailure(409, "CHECKOUT_NOT_READY");
        Instant now = Instant.now(clock);
        if (!checkout.expiresAt().isAfter(now)) throw new PaymentFailure(409, "CHECKOUT_EXPIRED");
        if (!"VND".equals(checkout.currency()) || checkout.total().signum() <= 0) throw new PaymentFailure(409, "PAYMENT_TOTAL_INVALID");
        var previous = repository.byCheckout(customer, checkoutId);
        if (previous.isPresent()) {
            if (!previous.get().idempotencyKey().equals(idempotencyKey)) throw new PaymentFailure(409, "PAYMENT_ALREADY_CREATED");
            return previous.get();
        }
        UUID id = UUID.randomUUID();
        String merchant = "LDYN-" + id;
        var initiation = provider.create(id, merchant, checkout.total(), checkout.currency(), checkout.expiresAt());
        var payment = new PaymentRepository.Payment(id, checkoutId, customer, provider.name(), merchant, initiation.providerReference(), checkout.total(), checkout.currency(), PaymentStatus.PENDING, idempotencyKey, initiation.redirectUrl(), checkout.expiresAt(), now, now, null, null);
        repository.insert(payment);
        return payment;
    }

    @Transactional
    public PaymentRepository.Payment get(UUID customer, UUID paymentId) {
        var payment = repository.byId(customer, paymentId).orElseThrow(() -> new PaymentFailure(404, "PAYMENT_NOT_FOUND"));
        if (payment.status() == PaymentStatus.PENDING && !payment.expiresAt().isAfter(Instant.now(clock))) {
            repository.markExpired(payment.id(), Instant.now(clock));
            return repository.byId(customer, paymentId).orElseThrow();
        }
        return payment;
    }

    public void webhook(String providerName, String signature, String rawPayload) {
        if (!provider.name().equals(providerName)) throw new PaymentFailure(400, "PAYMENT_PROVIDER_UNSUPPORTED");
        PaymentProvider.ProviderWebhook webhook;
        try {
            webhook = provider.parse(rawPayload);
            provider.verify(webhook, rawPayload, signature);
        } catch (PaymentFailure failure) {
            repository.recordRejected(providerName, null, null, null, null, null, hash(rawPayload), failure.code(), Instant.now(clock));
            throw failure;
        }
        try {
            transactions.executeWithoutResult(status -> process(webhook, providerName, rawPayload));
        } catch (PaymentFailure failure) {
            repository.recordRejected(providerName, webhook.eventId(), webhook.merchantReference(), webhook.providerReference(), webhook.amount(), webhook.currency(), hash(rawPayload), failure.code(), Instant.now(clock));
            throw failure;
        }
    }

    private void process(PaymentProvider.ProviderWebhook webhook, String providerName, String rawPayload) {
        Instant now = Instant.now(clock);
        var payment = repository.byMerchantForUpdate(webhook.merchantReference()).orElseThrow(() -> new PaymentFailure(404, "PAYMENT_REFERENCE_MISMATCH"));
        if (!providerName.equals(payment.provider()) || payment.providerReference() == null || !payment.providerReference().equals(webhook.providerReference())
                || payment.amount().compareTo(webhook.amount()) != 0 || !payment.currency().equals(webhook.currency())) {
            throw new PaymentFailure(409, "PAYMENT_VERIFICATION_MISMATCH");
        }
        if (!repository.insertReceipt(providerName, webhook.eventId(), webhook.merchantReference(), webhook.providerReference(), webhook.amount(), webhook.currency(), true, hash(rawPayload), "RECEIVED", null, now)) {
            return;
        }
        if (payment.status() != PaymentStatus.PENDING) { repository.markReceipt(providerName, webhook.eventId(), "DUPLICATE", now); return; }
        if (!payment.expiresAt().isAfter(now)) { repository.markExpired(payment.id(), now); repository.markReceipt(providerName, webhook.eventId(), "PROCESSED", now); return; }
        var checkout = repository.checkoutForUpdate(payment.customerId(), payment.checkoutId()).orElseThrow(() -> new PaymentFailure(404, "CHECKOUT_NOT_FOUND"));
        if (!"READY".equals(checkout.status()) || !checkout.expiresAt().isAfter(now)) { repository.markExpired(payment.id(), now); repository.markReceipt(providerName, webhook.eventId(), "PROCESSED", now); return; }
        if (webhook.status() == PaymentStatus.FAILED) { repository.markFailed(payment.id(), "PROVIDER_FAILED", now); repository.markReceipt(providerName, webhook.eventId(), "PROCESSED", now); return; }
        if (webhook.status() != PaymentStatus.PAID) throw new PaymentFailure(409, "PAYMENT_STATUS_INVALID");
        var reservations = repository.reservationIds(payment.checkoutId(), payment.customerId());
        if (reservations.size() != repository.checkoutItemCount(payment.checkoutId())) throw new PaymentFailure(409, "PAYMENT_RESERVATION_UNAVAILABLE");
        reservations.forEach(id -> inventory.finalizeReservation(id, payment.customerId()));
        repository.markPaid(payment.id(), webhook.providerReference(), now);
        orders.createFromPayment(payment.id(), payment.customerId(), payment.checkoutId());
        try {
            repository.insertOutbox(payment.id(), mapper.writeValueAsString(Map.of("paymentId", payment.id(), "checkoutId", payment.checkoutId(), "amount", payment.amount().toPlainString(), "currency", payment.currency(), "provider", providerName, "providerReference", webhook.providerReference(), "paidAt", now.toString())), now);
        } catch (JsonProcessingException e) { throw new PaymentFailure(500, "PAYMENT_OUTBOX_FAILED"); }
        repository.markReceipt(providerName, webhook.eventId(), "PROCESSED", now);
    }

    private static String hash(String value) { try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); } catch (Exception e) { throw new IllegalStateException(e); } }
}
