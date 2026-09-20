package com.ldyn.cart.infrastructure;

import com.ldyn.cart.domain.CartFailure;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CartRepository {
    public record Line(UUID productId, String sku, String slug, String status, String name,
            BigDecimal price, int quantity, String availability, Instant createdAt) { }
    private final JdbcTemplate jdbc;
    public CartRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public UUID ensureCart(UUID customer, Instant now) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO carts(id,customer_id,created_at,updated_at) VALUES(?,?,?,?) ON CONFLICT (customer_id) DO NOTHING",
                id, customer, Timestamp.from(now), Timestamp.from(now));
        return jdbc.query("SELECT id FROM carts WHERE customer_id=?", (rs, row) -> rs.getObject(1, UUID.class), customer)
                .stream().findFirst().orElseThrow(() -> new CartFailure(503, "CART_UNAVAILABLE", "Cart is temporarily unavailable"));
    }

    public UUID lockCart(UUID customer, Instant now) {
        UUID id = jdbc.query("SELECT id FROM carts WHERE customer_id=? FOR UPDATE", (rs, row) -> rs.getObject(1, UUID.class), customer)
                .stream().findFirst().orElseGet(() -> ensureCart(customer, now));
        jdbc.update("UPDATE carts SET updated_at=? WHERE id=?", Timestamp.from(now), id);
        return id;
    }

    public Optional<Line> product(UUID product, String locale, boolean lock) {
        String sql = "SELECT p.id,p.sku,p.slug,p.status,t.name,p.selling_price_vnd,"
                + "CASE WHEN p.status<>'PUBLISHED' THEN 'UNPUBLISHED' "
                + "WHEN i.enabled AND i.quantity-i.sold_quantity-COALESCE(h.held,0)>0 THEN 'AVAILABLE' ELSE 'UNAVAILABLE' END AS availability "
                + "FROM products p LEFT JOIN product_translations t ON t.product_id=p.id AND t.locale=? "
                + "LEFT JOIN inventory_items i ON i.product_id=p.id "
                + "LEFT JOIN LATERAL (SELECT COALESCE(SUM(r.quantity),0) AS held FROM inventory_reservations r WHERE r.product_id=p.id AND r.status='ACTIVE' AND r.expires_at>clock_timestamp()) h ON true "
                + "WHERE p.id=?" + (lock ? " FOR UPDATE" : "");
        return jdbc.query(sql, (rs, row) -> new Line(rs.getObject("id", UUID.class), rs.getString("sku"), rs.getString("slug"),
                rs.getString("status"), rs.getString("name"), rs.getBigDecimal("selling_price_vnd"), 0,
                rs.getString("availability"), null), locale, product).stream().findFirst();
    }

    public List<Line> cart(UUID customer, String locale) {
        return jdbc.query("SELECT ci.product_id,p.sku,p.slug,p.status,t.name,p.selling_price_vnd,ci.quantity,"
                + "CASE WHEN p.status<>'PUBLISHED' THEN 'UNPUBLISHED' WHEN i.enabled AND i.quantity-i.sold_quantity-COALESCE(h.held,0)>0 THEN 'AVAILABLE' ELSE 'UNAVAILABLE' END AS availability,ci.created_at "
                + "FROM carts c JOIN cart_items ci ON ci.cart_id=c.id JOIN products p ON p.id=ci.product_id "
                + "LEFT JOIN product_translations t ON t.product_id=p.id AND t.locale=? LEFT JOIN inventory_items i ON i.product_id=p.id "
                + "LEFT JOIN LATERAL (SELECT COALESCE(SUM(r.quantity),0) AS held FROM inventory_reservations r WHERE r.product_id=p.id AND r.status='ACTIVE' AND r.expires_at>clock_timestamp()) h ON true "
                + "WHERE c.customer_id=? ORDER BY ci.created_at,ci.product_id", (rs, row) -> new Line(rs.getObject("product_id", UUID.class),
                rs.getString("sku"), rs.getString("slug"), rs.getString("status"), rs.getString("name"), rs.getBigDecimal("selling_price_vnd"),
                rs.getInt("quantity"), rs.getString("availability"), rs.getTimestamp("created_at").toInstant()), locale, customer);
    }

    public Optional<Integer> lineQuantity(UUID cart, UUID product, boolean lock) {
        return jdbc.query("SELECT quantity FROM cart_items WHERE cart_id=? AND product_id=?" + (lock ? " FOR UPDATE" : ""),
                (rs, row) -> rs.getInt(1), cart, product).stream().findFirst();
    }
    public void insertLine(UUID cart, UUID product, int quantity, Instant now) {
        jdbc.update("INSERT INTO cart_items(cart_id,product_id,quantity,created_at,updated_at) VALUES(?,?,?,?,?)", cart, product, quantity, Timestamp.from(now), Timestamp.from(now));
    }
    public void updateLine(UUID cart, UUID product, int quantity, Instant now) {
        if (jdbc.update("UPDATE cart_items SET quantity=?,updated_at=? WHERE cart_id=? AND product_id=?", quantity, Timestamp.from(now), cart, product) != 1) throw CartFailure.missingLine();
    }
    public void removeLine(UUID cart, UUID product) { jdbc.update("DELETE FROM cart_items WHERE cart_id=? AND product_id=?", cart, product); }
    public void clear(UUID customer) { jdbc.update("DELETE FROM cart_items WHERE cart_id IN (SELECT id FROM carts WHERE customer_id=?)", customer); }

    public List<Line> wishlist(UUID customer, String locale) {
        return jdbc.query("SELECT w.product_id,p.sku,p.slug,p.status,t.name,p.selling_price_vnd,"
                + "CASE WHEN p.status<>'PUBLISHED' THEN 'UNPUBLISHED' WHEN i.enabled AND i.quantity-i.sold_quantity-COALESCE(h.held,0)>0 THEN 'AVAILABLE' ELSE 'UNAVAILABLE' END AS availability,w.created_at "
                + "FROM wishlists w JOIN products p ON p.id=w.product_id LEFT JOIN product_translations t ON t.product_id=p.id AND t.locale=? "
                + "LEFT JOIN inventory_items i ON i.product_id=p.id LEFT JOIN LATERAL (SELECT COALESCE(SUM(r.quantity),0) AS held FROM inventory_reservations r WHERE r.product_id=p.id AND r.status='ACTIVE' AND r.expires_at>clock_timestamp()) h ON true "
                + "WHERE w.customer_id=? ORDER BY w.created_at,w.product_id", (rs, row) -> new Line(rs.getObject("product_id", UUID.class),
                rs.getString("sku"), rs.getString("slug"), rs.getString("status"), rs.getString("name"), rs.getBigDecimal("selling_price_vnd"),
                0, rs.getString("availability"), rs.getTimestamp("created_at").toInstant()), locale, customer);
    }
    public void addWishlist(UUID customer, UUID product, Instant now) {
        jdbc.update("INSERT INTO wishlists(customer_id,product_id,created_at) VALUES(?,?,?) ON CONFLICT (customer_id,product_id) DO NOTHING", customer, product, Timestamp.from(now));
    }
    public void removeWishlist(UUID customer, UUID product) { jdbc.update("DELETE FROM wishlists WHERE customer_id=? AND product_id=?", customer, product); }
}
