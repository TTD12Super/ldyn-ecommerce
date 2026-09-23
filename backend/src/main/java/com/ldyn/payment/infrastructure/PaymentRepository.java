package com.ldyn.payment.infrastructure;

import com.ldyn.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class PaymentRepository {
    public record CheckoutSnapshot(UUID id, UUID customerId, String status, BigDecimal total, String currency, Instant expiresAt) { }
    public record Payment(UUID id, UUID checkoutId, UUID customerId, String provider, String merchantReference, String providerReference,
            BigDecimal amount, String currency, PaymentStatus status, String idempotencyKey, String redirectUrl, Instant expiresAt,
            Instant createdAt, Instant updatedAt, Instant paidAt, String failureCode) { }
    private final JdbcTemplate jdbc;
    public PaymentRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Optional<CheckoutSnapshot> checkoutForUpdate(UUID customer, UUID checkoutId) {
        return jdbc.query("SELECT id,customer_id,status,total,currency,reservation_expires_at FROM checkouts WHERE id=? AND customer_id=? FOR UPDATE",
                (rs, row) -> new CheckoutSnapshot(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getString(3), rs.getBigDecimal(4), rs.getString(5), rs.getTimestamp(6).toInstant()), checkoutId, customer).stream().findFirst();
    }
    public Optional<Payment> byIdempotency(UUID customer, String key) { return query("SELECT * FROM payment_intents WHERE customer_id=? AND idempotency_key=?", customer, key); }
    public Optional<Payment> byCheckout(UUID customer, UUID checkoutId) { return query("SELECT * FROM payment_intents WHERE customer_id=? AND checkout_id=?", customer, checkoutId); }
    public Optional<Payment> byId(UUID customer, UUID id) { return query("SELECT * FROM payment_intents WHERE customer_id=? AND id=?", customer, id); }
    public Optional<Payment> byMerchantForUpdate(String merchant) { return query("SELECT * FROM payment_intents WHERE merchant_reference=? FOR UPDATE", merchant); }
    public void insert(Payment payment) {
        jdbc.update("INSERT INTO payment_intents(id,checkout_id,customer_id,provider,merchant_reference,provider_reference,amount,currency,status,idempotency_key,redirect_url,expires_at,created_at,updated_at) VALUES(?,?,?,?,?,?,?,?,'PENDING',?,?,?,?,?)",
                payment.id(), payment.checkoutId(), payment.customerId(), payment.provider(), payment.merchantReference(), payment.providerReference(), payment.amount(), payment.currency(), payment.idempotencyKey(), payment.redirectUrl(), ts(payment.expiresAt()), ts(payment.createdAt()), ts(payment.updatedAt()));
    }
    public void markExpired(UUID id, Instant now) { jdbc.update("UPDATE payment_intents SET status='EXPIRED',updated_at=?,failure_code='PAYMENT_EXPIRED' WHERE id=? AND status='PENDING'", ts(now), id); }
    public void markFailed(UUID id, String code, Instant now) { jdbc.update("UPDATE payment_intents SET status='FAILED',updated_at=?,failure_code=? WHERE id=? AND status='PENDING'", ts(now), code, id); }
    public void markPaid(UUID id, String providerReference, Instant now) { jdbc.update("UPDATE payment_intents SET status='PAID',provider_reference=?,paid_at=?,updated_at=? WHERE id=? AND status='PENDING'", providerReference, ts(now), ts(now), id); }
    public List<UUID> reservationIds(UUID checkoutId, UUID customer) { return jdbc.queryForList("SELECT id FROM inventory_reservations WHERE checkout_id=? AND user_id=? ORDER BY product_id,id FOR UPDATE", UUID.class, checkoutId, customer); }
    public int checkoutItemCount(UUID checkoutId) { return jdbc.queryForObject("SELECT count(*) FROM checkout_items WHERE checkout_id=?", Integer.class, checkoutId); }
    public boolean insertReceipt(String provider, String eventId, String merchant, String providerRef, BigDecimal amount, String currency, boolean signatureValid, String payloadHash, String status, String error, Instant now) {
        return jdbc.update("INSERT INTO payment_webhook_receipts(id,provider,event_id,merchant_reference,provider_reference,amount,currency,signature_valid,payload_hash,status,error_code,received_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?) ON CONFLICT(provider,event_id) DO NOTHING",
                UUID.randomUUID(), provider, eventId, merchant, providerRef, amount, currency, signatureValid, payloadHash, status, error, ts(now)) == 1;
    }
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordRejected(String provider, String eventId, String merchant, String providerRef, BigDecimal amount, String currency, String payloadHash, String error, Instant now) {
        if (eventId == null || eventId.isBlank()) eventId = "invalid-" + UUID.randomUUID();
        jdbc.update("INSERT INTO payment_webhook_receipts(id,provider,event_id,merchant_reference,provider_reference,amount,currency,signature_valid,payload_hash,status,error_code,received_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?) ON CONFLICT(provider,event_id) DO UPDATE SET status='REJECTED',error_code=excluded.error_code,signature_valid=false",
                UUID.randomUUID(), provider == null ? "unknown" : provider, eventId, merchant, providerRef, amount, currency, false, payloadHash, "REJECTED", error, ts(now));
    }
    public void markReceipt(String provider, String eventId, String status, Instant now) { jdbc.update("UPDATE payment_webhook_receipts SET status=?,processed_at=? WHERE provider=? AND event_id=?", status, ts(now), provider, eventId); }
    public boolean insertOutbox(UUID paymentId, String payload, Instant now) {
        return jdbc.update("INSERT INTO outbox_events(id,aggregate_type,aggregate_id,event_type,payload,occurred_at) VALUES(?,?,?,?,?::jsonb,?) ON CONFLICT(aggregate_type,aggregate_id,event_type) DO NOTHING", UUID.randomUUID(), "PAYMENT", paymentId, "PaymentCompleted", payload, ts(now)) == 1;
    }
    private Optional<Payment> query(String sql, Object... args) { return jdbc.query(sql, this::payment, args).stream().findFirst(); }
    private Payment payment(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new Payment(rs.getObject("id", UUID.class), rs.getObject("checkout_id", UUID.class), rs.getObject("customer_id", UUID.class), rs.getString("provider"), rs.getString("merchant_reference"), rs.getString("provider_reference"), rs.getBigDecimal("amount"), rs.getString("currency"), PaymentStatus.valueOf(rs.getString("status")), rs.getString("idempotency_key"), rs.getString("redirect_url"), rs.getTimestamp("expires_at").toInstant(), rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant(), rs.getTimestamp("paid_at") == null ? null : rs.getTimestamp("paid_at").toInstant(), rs.getString("failure_code"));
    }
    private static Timestamp ts(Instant i) { return Timestamp.from(i); }
}
