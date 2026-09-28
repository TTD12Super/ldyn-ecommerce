package com.ldyn.shipping.infrastructure;

import com.ldyn.shipping.domain.ShipmentStatus;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ShippingRepository {
    public record Shipment(UUID id, UUID orderId, String provider, ShipmentStatus status, String providerReference,
            String trackingNumber, BigDecimal customerShippingFee, BigDecimal carrierCost, int attemptCount,
            String lastError, Instant requestedAt, Instant createdAt, Instant updatedAt, Instant deliveredAt) { }

    private final JdbcTemplate jdbc;
    public ShippingRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean request(UUID id, UUID orderId, String provider, Instant now) {
        boolean inserted = jdbc.update("INSERT INTO shipments(id,order_id,provider,status,requested_at,created_at,updated_at) VALUES(?,?,?,'NOT_CREATED',?,?,?) ON CONFLICT(order_id) DO NOTHING",
                id, orderId, provider, ts(now), ts(now), ts(now)) == 1;
        if (inserted) jdbc.update("INSERT INTO outbox_events(id,aggregate_type,aggregate_id,event_type,payload,occurred_at) VALUES(?,?,?,?,?::jsonb,?) ON CONFLICT(aggregate_type,aggregate_id,event_type) DO NOTHING",
                UUID.randomUUID(), "ORDER", orderId, "ShipmentRequested", "{\"orderId\":\"" + orderId + "\",\"shipmentId\":\"" + id + "\"}", ts(now));
        return inserted;
    }

    public List<UUID> pendingIds(int limit) {
        return jdbc.query("SELECT id FROM shipments WHERE status='NOT_CREATED' ORDER BY requested_at,id LIMIT ? FOR UPDATE SKIP LOCKED",
                (rs, row) -> rs.getObject("id", UUID.class), limit);
    }

    public Optional<Shipment> byId(UUID id) { return query("WHERE id=?", id).stream().findFirst(); }
    public Optional<Shipment> byIdForUpdate(UUID id) { return query("WHERE id=? FOR UPDATE", id).stream().findFirst(); }
    public Optional<Shipment> byCustomerOrder(UUID customer, UUID orderId) {
        return query("WHERE order_id=? AND EXISTS (SELECT 1 FROM orders o WHERE o.id=shipments.order_id AND o.customer_id=?)", orderId, customer).stream().findFirst();
    }
    public Optional<Shipment> byOrder(UUID orderId) { return query("WHERE order_id=?", orderId).stream().findFirst(); }

    public void markCreated(UUID id, String reference, String tracking, ShipmentStatus status, BigDecimal cost, Instant now) {
        jdbc.update("UPDATE shipments SET status=?,provider_reference=?,tracking_number=?,carrier_cost=?,last_error=NULL,attempt_count=attempt_count+1,updated_at=?,delivered_at=CASE WHEN ?='DELIVERED' THEN COALESCE(delivered_at,?) ELSE delivered_at END WHERE id=? AND status='NOT_CREATED'",
                status.name(), reference, tracking, cost, ts(now), status.name(), ts(now), id);
    }

    public void recordFailure(UUID id, String error, Instant now) {
        jdbc.update("UPDATE shipments SET attempt_count=attempt_count+1,last_error=?,updated_at=? WHERE id=? AND status='NOT_CREATED'", truncate(error), ts(now), id);
    }

    public void updateStatus(UUID id, ShipmentStatus status, String reference, String tracking, BigDecimal cost, Instant now) {
        jdbc.update("UPDATE shipments SET status=?,provider_reference=COALESCE(?,provider_reference),tracking_number=COALESCE(?,tracking_number),carrier_cost=COALESCE(?,carrier_cost),last_error=NULL,updated_at=?,delivered_at=CASE WHEN ?='DELIVERED' THEN COALESCE(delivered_at,?) ELSE delivered_at END WHERE id=?",
                status.name(), reference, tracking, cost, ts(now), status.name(), ts(now), id);
    }

    public boolean retry(UUID id) { return jdbc.update("UPDATE shipments SET status='NOT_CREATED',last_error=NULL,updated_at=clock_timestamp() WHERE id=? AND status='NOT_CREATED'", id) == 1; }

    private List<Shipment> query(String where, Object... args) {
        return jdbc.query("SELECT id,order_id,provider,status,provider_reference,tracking_number,customer_shipping_fee,carrier_cost,attempt_count,last_error,requested_at,created_at,updated_at,delivered_at FROM shipments " + where,
                (rs, row) -> new Shipment(rs.getObject("id", UUID.class), rs.getObject("order_id", UUID.class), rs.getString("provider"), ShipmentStatus.valueOf(rs.getString("status")),
                        rs.getString("provider_reference"), rs.getString("tracking_number"), rs.getBigDecimal("customer_shipping_fee"), rs.getBigDecimal("carrier_cost"), rs.getInt("attempt_count"), rs.getString("last_error"),
                        rs.getTimestamp("requested_at").toInstant(), rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant(), instant(rs, "delivered_at")), args);
    }
    private static Timestamp ts(Instant value) { return Timestamp.from(value); }
    private static Instant instant(java.sql.ResultSet rs, String column) throws java.sql.SQLException { return rs.getTimestamp(column) == null ? null : rs.getTimestamp(column).toInstant(); }
    private static String truncate(String value) { return value == null ? "SHIPPING_PROVIDER_UNAVAILABLE" : value.substring(0, Math.min(value.length(), 500)); }
}
