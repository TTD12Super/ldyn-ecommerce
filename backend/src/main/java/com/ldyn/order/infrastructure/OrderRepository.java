package com.ldyn.order.infrastructure;

import com.ldyn.order.domain.OrderStatus;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepository {
    public record Order(UUID id, String orderNumber, UUID customerId, String customerEmail, UUID checkoutId,
            UUID paymentId, String paymentProvider, String paymentReference, OrderStatus status,
            BigDecimal subtotal, BigDecimal shippingFee, BigDecimal total, String currency,
            Instant createdAt, Instant updatedAt, Instant confirmedAt, Instant completedAt, Instant cancelledAt,
            List<Item> items, AddressSnapshot address, List<StatusHistory> statusHistory) { }
    public record OrderListItem(UUID id, String orderNumber, UUID customerId, String customerEmail,
            OrderStatus status, BigDecimal total, String currency, Instant createdAt, int itemCount) { }
    public record Item(UUID id, UUID productId, int quantity, String sku, String name, String slug,
            BigDecimal unitPrice, BigDecimal lineTotal, String currency) { }
    public record AddressSnapshot(String recipientName, String phone, String provinceCode, String provinceName,
            String wardCode, String wardName, String addressLine, String postalCode, String label) { }
    public record StatusHistory(UUID id, OrderStatus fromStatus, OrderStatus toStatus, String actorType,
            UUID actorId, String reason, Instant createdAt) { }
    public record PaymentSource(UUID paymentId, UUID customerId, UUID checkoutId, String paymentStatus,
            String provider, String providerReference, BigDecimal amount, String currency) { }

    private final JdbcTemplate jdbc;

    public OrderRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Optional<Order> byCustomer(UUID customer, UUID id) {
        return base("WHERE o.customer_id=? AND o.id=?", customer, id).stream().findFirst().map(this::hydrate);
    }

    public Optional<Order> byId(UUID id) {
        return base("WHERE o.id=?", id).stream().findFirst().map(this::hydrate);
    }

    public Optional<Order> byPaymentForUpdate(UUID paymentId) {
        return base("WHERE o.payment_id=? FOR UPDATE", paymentId).stream().findFirst().map(this::hydrate);
    }

    public List<OrderListItem> customerList(UUID customer) {
        return list("WHERE o.customer_id=? ORDER BY o.created_at DESC, o.id DESC", customer);
    }

    public List<OrderListItem> adminList() {
        return list("ORDER BY o.created_at DESC, o.id DESC");
    }

    public Optional<Order> baseForUpdate(UUID id) {
        return base("WHERE o.id=? FOR UPDATE", id).stream().findFirst().map(this::hydrate);
    }

    public Optional<PaymentSource> paymentSourceForUpdate(UUID paymentId, UUID customer, UUID checkoutId) {
        return jdbc.query("SELECT p.id,p.customer_id,p.checkout_id,p.status,p.provider,p.provider_reference,p.amount,p.currency "
                        + "FROM payment_intents p JOIN checkouts c ON c.id=p.checkout_id "
                        + "WHERE p.id=? AND p.customer_id=? AND p.checkout_id=? FOR UPDATE OF p,c",
                (rs, row) -> new PaymentSource(rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class),
                        rs.getObject("checkout_id", UUID.class), rs.getString("status"), rs.getString("provider"),
                        rs.getString("provider_reference"), rs.getBigDecimal("amount"), rs.getString("currency")),
                paymentId, customer, checkoutId).stream().findFirst();
    }

    public List<Item> checkoutItems(UUID checkoutId) {
        return jdbc.query("SELECT product_id,quantity,sku,name,slug,unit_price,line_total,currency FROM checkout_items WHERE checkout_id=? ORDER BY product_id",
                (rs, row) -> new Item(UUID.randomUUID(), rs.getObject("product_id", UUID.class), rs.getInt("quantity"),
                        rs.getString("sku"), rs.getString("name"), rs.getString("slug"), rs.getBigDecimal("unit_price"),
                        rs.getBigDecimal("line_total"), rs.getString("currency")), checkoutId);
    }

    public AddressSnapshot checkoutAddress(UUID checkoutId) {
        return jdbc.query("SELECT recipient_name,phone,province_code,province_name,ward_code,ward_name,address_line,postal_code,label FROM checkout_address_snapshots WHERE checkout_id=?",
                (rs, row) -> new AddressSnapshot(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9)), checkoutId)
                .stream().findFirst().orElseThrow(() -> new IllegalStateException("Missing checkout address snapshot"));
    }

    public void insertOrder(UUID id, String orderNumber, PaymentSource payment, OrderStatus status, BigDecimal subtotal,
            BigDecimal shippingFee, BigDecimal total, Instant now) {
        jdbc.update("INSERT INTO orders(id,order_number,customer_id,checkout_id,payment_id,payment_provider,payment_reference,status,subtotal,shipping_fee,total,currency,created_at,updated_at,confirmed_at) "
                        + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id, orderNumber, payment.customerId(), payment.checkoutId(), payment.paymentId(), payment.provider(),
                payment.providerReference(), status.name(), subtotal, shippingFee, total, payment.currency(), ts(now), ts(now),
                status == OrderStatus.CONFIRMED ? ts(now) : null);
    }

    public void insertItem(UUID orderId, Item item) {
        jdbc.update("INSERT INTO order_items(id,order_id,product_id,quantity,sku,name,slug,unit_price,line_total,currency) VALUES(?,?,?,?,?,?,?,?,?,?)",
                UUID.randomUUID(), orderId, item.productId(), item.quantity(), item.sku(), item.name(), item.slug(), item.unitPrice(), item.lineTotal(), item.currency());
    }

    public void insertAddress(UUID orderId, AddressSnapshot address) {
        jdbc.update("INSERT INTO order_address_snapshots(order_id,recipient_name,phone,province_code,province_name,ward_code,ward_name,address_line,postal_code,label) VALUES(?,?,?,?,?,?,?,?,?,?)",
                orderId, address.recipientName(), address.phone(), address.provinceCode(), address.provinceName(), address.wardCode(),
                address.wardName(), address.addressLine(), address.postalCode(), address.label());
    }

    public void insertHistory(UUID orderId, OrderStatus from, OrderStatus to, String actorType, UUID actorId, String reason, Instant now) {
        jdbc.update("INSERT INTO order_status_history(id,order_id,from_status,to_status,actor_type,actor_id,reason,created_at) VALUES(?,?,?,?,?,?,?,?)",
                UUID.randomUUID(), orderId, from == null ? null : from.name(), to.name(), actorType, actorId, reason, ts(now));
    }

    public void updateStatus(UUID id, OrderStatus next, Instant now) {
        jdbc.update("UPDATE orders SET status=?,updated_at=?,completed_at=CASE WHEN ?='COMPLETED' THEN COALESCE(completed_at,?) ELSE completed_at END,"
                        + "cancelled_at=CASE WHEN ?='CANCELLED' THEN COALESCE(cancelled_at,?) ELSE cancelled_at END WHERE id=?",
                next.name(), ts(now), next.name(), ts(now), next.name(), ts(now), id);
    }

    public boolean insertOrderOutbox(UUID orderId, String payload, Instant now) {
        return jdbc.update("INSERT INTO outbox_events(id,aggregate_type,aggregate_id,event_type,payload,occurred_at) VALUES(?,?,?,?,?::jsonb,?) ON CONFLICT(aggregate_type,aggregate_id,event_type) DO NOTHING",
                UUID.randomUUID(), "ORDER", orderId, "OrderCreated", payload, ts(now)) == 1;
    }

    public Instant now() { return jdbc.queryForObject("SELECT clock_timestamp()", java.time.OffsetDateTime.class).toInstant(); }

    private List<Base> base(String where, Object... args) {
        return jdbc.query("SELECT o.id,o.order_number,o.customer_id,u.email,o.checkout_id,o.payment_id,o.payment_provider,o.payment_reference,o.status,o.subtotal,o.shipping_fee,o.total,o.currency,o.created_at,o.updated_at,o.confirmed_at,o.completed_at,o.cancelled_at FROM orders o JOIN users u ON u.id=o.customer_id " + where,
                this::baseRow, args);
    }

    private List<OrderListItem> list(String suffix, Object... args) {
        return jdbc.query("SELECT o.id,o.order_number,o.customer_id,u.email,o.status,o.total,o.currency,o.created_at,(SELECT count(*) FROM order_items oi WHERE oi.order_id=o.id) AS item_count "
                        + "FROM orders o JOIN users u ON u.id=o.customer_id " + suffix,
                (rs, row) -> new OrderListItem(rs.getObject("id", UUID.class), rs.getString("order_number"), rs.getObject("customer_id", UUID.class),
                        rs.getString("email"), OrderStatus.valueOf(rs.getString("status")), rs.getBigDecimal("total"), rs.getString("currency"),
                        rs.getTimestamp("created_at").toInstant(), rs.getInt("item_count")), args);
    }

    private Order hydrate(Base base) {
        var items = jdbc.query("SELECT id,product_id,quantity,sku,name,slug,unit_price,line_total,currency FROM order_items WHERE order_id=? ORDER BY id",
                (rs, row) -> new Item(rs.getObject("id", UUID.class), rs.getObject("product_id", UUID.class), rs.getInt("quantity"),
                        rs.getString("sku"), rs.getString("name"), rs.getString("slug"), rs.getBigDecimal("unit_price"), rs.getBigDecimal("line_total"), rs.getString("currency")), base.id);
        var address = jdbc.query("SELECT recipient_name,phone,province_code,province_name,ward_code,ward_name,address_line,postal_code,label FROM order_address_snapshots WHERE order_id=?",
                (rs, row) -> new AddressSnapshot(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9)), base.id)
                .stream().findFirst().orElseThrow();
        var history = jdbc.query("SELECT id,from_status,to_status,actor_type,actor_id,reason,created_at FROM order_status_history WHERE order_id=? ORDER BY created_at,id",
                (rs, row) -> new StatusHistory(rs.getObject("id", UUID.class), nullableStatus(rs.getString("from_status")), OrderStatus.valueOf(rs.getString("to_status")), rs.getString("actor_type"), rs.getObject("actor_id", UUID.class), rs.getString("reason"), rs.getTimestamp("created_at").toInstant()), base.id);
        return new Order(base.id, base.orderNumber, base.customerId, base.customerEmail, base.checkoutId, base.paymentId, base.paymentProvider,
                base.paymentReference, base.status, base.subtotal, base.shippingFee, base.total, base.currency, base.createdAt, base.updatedAt,
                base.confirmedAt, base.completedAt, base.cancelledAt, items, address, history);
    }

    private Base baseRow(ResultSet rs, int row) throws SQLException {
        return new Base(rs.getObject("id", UUID.class), rs.getString("order_number"), rs.getObject("customer_id", UUID.class), rs.getString("email"),
                rs.getObject("checkout_id", UUID.class), rs.getObject("payment_id", UUID.class), rs.getString("payment_provider"), rs.getString("payment_reference"),
                OrderStatus.valueOf(rs.getString("status")), rs.getBigDecimal("subtotal"), rs.getBigDecimal("shipping_fee"), rs.getBigDecimal("total"), rs.getString("currency"),
                rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant(), instant(rs, "confirmed_at"), instant(rs, "completed_at"), instant(rs, "cancelled_at"));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException { return rs.getTimestamp(column) == null ? null : rs.getTimestamp(column).toInstant(); }
    private static OrderStatus nullableStatus(String value) { return value == null ? null : OrderStatus.valueOf(value); }
    private static Timestamp ts(Instant value) { return Timestamp.from(value); }
    private record Base(UUID id, String orderNumber, UUID customerId, String customerEmail, UUID checkoutId, UUID paymentId,
            String paymentProvider, String paymentReference, OrderStatus status, BigDecimal subtotal, BigDecimal shippingFee, BigDecimal total,
            String currency, Instant createdAt, Instant updatedAt, Instant confirmedAt, Instant completedAt, Instant cancelledAt) { }
}
