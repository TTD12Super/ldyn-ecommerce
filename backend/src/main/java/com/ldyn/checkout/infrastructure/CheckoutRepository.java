package com.ldyn.checkout.infrastructure;

import com.ldyn.checkout.domain.AddressFailure;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CheckoutRepository {
    public record Address(UUID id, UUID customerId, String recipientName, String phone, String provinceCode,
            String provinceName, String wardCode, String wardName, String addressLine, String postalCode,
            String label, boolean defaultAddress, Instant createdAt, Instant updatedAt) { }
    public record CartLine(UUID productId, String sku, String slug, String name, BigDecimal unitPrice, int quantity, String status) { }
    public record ExistingCheckout(UUID id, UUID addressId) { }
    public record Item(UUID productId, String sku, String name, String slug, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) { }
    public record Checkout(UUID id, UUID customerId, String status, BigDecimal subtotal, BigDecimal shippingFee,
            BigDecimal total, Instant reservationExpiresAt, UUID addressId, Instant createdAt, List<Item> items, AddressSnapshot address) { }
    public record AddressSnapshot(String recipientName, String phone, String provinceCode, String provinceName,
            String wardCode, String wardName, String addressLine, String postalCode, String label) { }

    private final JdbcTemplate jdbc;
    public CheckoutRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<Address> addresses(UUID customer) {
        return jdbc.query("SELECT * FROM customer_addresses WHERE customer_id=? ORDER BY is_default DESC, created_at, id",
                this::address, customer);
    }
    public Optional<Address> address(UUID customer, UUID id) {
        return jdbc.query("SELECT * FROM customer_addresses WHERE customer_id=? AND id=?", this::address, customer, id)
                .stream().findFirst();
    }
    public UUID createAddress(UUID customer, AddressInput input, Instant now) {
        if (input.defaultAddress()) jdbc.update("UPDATE customer_addresses SET is_default=false,updated_at=? WHERE customer_id=?", Timestamp.from(now), customer);
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO customer_addresses(id,customer_id,recipient_name,phone,province_code,province_name,ward_code,ward_name,address_line,postal_code,label,is_default,created_at,updated_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id, customer, input.recipientName(), input.phone(), input.provinceCode(), input.provinceName(), input.wardCode(), input.wardName(), input.addressLine(), input.postalCode(), input.label(), input.defaultAddress(), Timestamp.from(now), Timestamp.from(now));
        return id;
    }
    public void updateAddress(UUID customer, UUID id, AddressInput input, Instant now) {
        if (address(customer, id).isEmpty()) throw new AddressFailure(404, "ADDRESS_NOT_FOUND");
        if (input.defaultAddress()) jdbc.update("UPDATE customer_addresses SET is_default=false,updated_at=? WHERE customer_id=? AND id<>?", Timestamp.from(now), customer, id);
        jdbc.update("UPDATE customer_addresses SET recipient_name=?,phone=?,province_code=?,province_name=?,ward_code=?,ward_name=?,address_line=?,postal_code=?,label=?,is_default=?,updated_at=? WHERE customer_id=? AND id=?",
                input.recipientName(), input.phone(), input.provinceCode(), input.provinceName(), input.wardCode(), input.wardName(), input.addressLine(), input.postalCode(), input.label(), input.defaultAddress(), Timestamp.from(now), customer, id);
    }
    public void deleteAddress(UUID customer, UUID id) {
        if (jdbc.update("DELETE FROM customer_addresses WHERE customer_id=? AND id=?", customer, id) != 1) throw new AddressFailure(404, "ADDRESS_NOT_FOUND");
    }

    public List<CartLine> cartLines(UUID customer, String locale) {
        return jdbc.query("SELECT ci.product_id,p.sku,p.slug,t.name,p.selling_price_vnd,ci.quantity,p.status FROM carts c JOIN cart_items ci ON ci.cart_id=c.id JOIN products p ON p.id=ci.product_id JOIN product_translations t ON t.product_id=p.id AND t.locale=? WHERE c.customer_id=? ORDER BY ci.product_id FOR UPDATE OF ci",
                (rs, row) -> new CartLine(rs.getObject("product_id", UUID.class), rs.getString("sku"), rs.getString("slug"), rs.getString("name"), rs.getBigDecimal("selling_price_vnd"), rs.getInt("quantity"), rs.getString("status")), locale, customer);
    }
    public Instant now() { return jdbc.queryForObject("SELECT clock_timestamp()", java.time.OffsetDateTime.class).toInstant(); }
    public boolean insertCheckout(UUID id, UUID customer, UUID addressId, String status, BigDecimal subtotal, BigDecimal shippingFee,
            BigDecimal total, Instant expires, String key, Instant now) {
        return jdbc.update("INSERT INTO checkouts(id,customer_id,address_id,status,subtotal,shipping_fee,total,currency,reservation_expires_at,idempotency_key,created_at,updated_at) VALUES(?,?,?,'READY',?,?,?,'VND',?,?,?,?) ON CONFLICT (customer_id,idempotency_key) DO NOTHING",
                id, customer, addressId, subtotal, shippingFee, total, Timestamp.from(expires), key, Timestamp.from(now), Timestamp.from(now)) == 1;
    }
    public Optional<ExistingCheckout> byKey(UUID customer, String key) {
        return jdbc.query("SELECT id,address_id FROM checkouts WHERE customer_id=? AND idempotency_key=?", (rs, row) -> new ExistingCheckout(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class)), customer, key).stream().findFirst();
    }
    public void insertItem(UUID checkout, CartLine line, BigDecimal total) {
        jdbc.update("INSERT INTO checkout_items(checkout_id,product_id,quantity,sku,name,slug,unit_price,line_total,currency) VALUES(?,?,?,?,?,?,?,?,'VND')",
                checkout, line.productId(), line.quantity(), line.sku(), line.name(), line.slug(), line.unitPrice(), total);
    }
    public void insertSnapshot(UUID checkout, AddressSnapshot address) {
        jdbc.update("INSERT INTO checkout_address_snapshots(checkout_id,recipient_name,phone,province_code,province_name,ward_code,ward_name,address_line,postal_code,label) VALUES(?,?,?,?,?,?,?,?,?,?)",
                checkout, address.recipientName(), address.phone(), address.provinceCode(), address.provinceName(), address.wardCode(), address.wardName(), address.addressLine(), address.postalCode(), address.label());
    }
    public Optional<Checkout> checkout(UUID customer, UUID id) {
        var rows = jdbc.query("SELECT id,customer_id,status,subtotal,shipping_fee,total,reservation_expires_at,address_id,created_at FROM checkouts WHERE customer_id=? AND id=?", (rs, row) -> new CheckoutBase(rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class), rs.getString("status"), rs.getBigDecimal("subtotal"), rs.getBigDecimal("shipping_fee"), rs.getBigDecimal("total"), rs.getTimestamp("reservation_expires_at").toInstant(), rs.getObject("address_id", UUID.class), rs.getTimestamp("created_at").toInstant()), customer, id);
        if (rows.isEmpty()) return Optional.empty();
        var base = rows.get(0);
        var items = jdbc.query("SELECT product_id,sku,name,slug,quantity,unit_price,line_total FROM checkout_items WHERE checkout_id=? ORDER BY product_id", (rs, row) -> new Item(rs.getObject("product_id", UUID.class), rs.getString("sku"), rs.getString("name"), rs.getString("slug"), rs.getInt("quantity"), rs.getBigDecimal("unit_price"), rs.getBigDecimal("line_total")), id);
        var snapshot = jdbc.query("SELECT recipient_name,phone,province_code,province_name,ward_code,ward_name,address_line,postal_code,label FROM checkout_address_snapshots WHERE checkout_id=?", (rs, row) -> new AddressSnapshot(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9)), id).stream().findFirst().orElseThrow();
        return Optional.of(new Checkout(base.id(), base.customerId(), base.status(), base.subtotal(), base.shippingFee(), base.total(), base.expires(), base.addressId(), base.createdAt(), items, snapshot));
    }
    public void expireCheckout(UUID customer, UUID id, Instant now) {
        jdbc.update("UPDATE checkouts SET status='EXPIRED',updated_at=? WHERE customer_id=? AND id=? AND status='READY' AND reservation_expires_at<=?", Timestamp.from(now), customer, id, Timestamp.from(now));
    }

    public record AddressInput(String recipientName, String phone, String provinceCode, String provinceName,
            String wardCode, String wardName, String addressLine, String postalCode, String label, boolean defaultAddress) { }
    private record CheckoutBase(UUID id, UUID customerId, String status, BigDecimal subtotal, BigDecimal shippingFee,
            BigDecimal total, Instant expires, UUID addressId, Instant createdAt) { }
    private Address address(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new Address(rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class), rs.getString("recipient_name"), rs.getString("phone"), rs.getString("province_code"), rs.getString("province_name"), rs.getString("ward_code"), rs.getString("ward_name"), rs.getString("address_line"), rs.getString("postal_code"), rs.getString("label"), rs.getBoolean("is_default"), rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant());
    }
}
