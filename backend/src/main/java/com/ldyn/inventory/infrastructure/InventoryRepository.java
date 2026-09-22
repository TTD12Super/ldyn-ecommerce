package com.ldyn.inventory.infrastructure;

import com.ldyn.inventory.domain.InventoryFailure;
import com.ldyn.inventory.domain.Reservation;
import com.ldyn.inventory.domain.Reservation.State;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class InventoryRepository {
    public record Item(int quantity, int soldQuantity, boolean enabled) { }
    private final JdbcTemplate jdbc;
    public InventoryRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean lockProduct(UUID id) {
        return jdbc.query("SELECT status FROM products WHERE id=? FOR UPDATE", (rs, row) -> rs.getString(1), id)
                .stream().findFirst().orElseThrow(() -> new InventoryFailure("PRODUCT_NOT_FOUND")).equals("PUBLISHED");
    }
    public Optional<Item> lockItem(UUID id) {
        return jdbc.query("SELECT quantity,sold_quantity,enabled FROM inventory_items WHERE product_id=? FOR UPDATE",
                (rs, row) -> new Item(rs.getInt(1), rs.getInt(2), rs.getBoolean(3)), id).stream().findFirst();
    }
    public Instant now() { return jdbc.queryForObject("SELECT clock_timestamp()", java.time.OffsetDateTime.class).toInstant(); }
    public void initialize(UUID product, int quantity) {
        jdbc.update("INSERT INTO inventory_items(product_id,quantity) VALUES(?,?)", product, quantity);
    }
    public void enabled(UUID product, boolean enabled) {
        jdbc.update("UPDATE inventory_items SET enabled=? WHERE product_id=?", enabled, product);
    }
    public long held(UUID product, Instant now) {
        return jdbc.queryForObject("SELECT coalesce(sum(quantity),0) FROM inventory_reservations WHERE product_id=? AND status='ACTIVE' AND expires_at>?",
                Long.class, product, Timestamp.from(now));
    }
    public Optional<Reservation> reservation(UUID id) {
        return jdbc.query("SELECT * FROM inventory_reservations WHERE id=?", (rs, row) -> new Reservation(
                rs.getObject("id", UUID.class), rs.getObject("product_id", UUID.class), rs.getObject("user_id", UUID.class),
                rs.getInt("quantity"), State.valueOf(rs.getString("status")), rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("expires_at").toInstant(), rs.getTimestamp("ended_at") == null ? null : rs.getTimestamp("ended_at").toInstant()), id)
                .stream().findFirst();
    }
    public void insert(UUID id, UUID product, UUID user, int quantity, Instant now, Instant expiry) {
        insert(id, product, user, quantity, now, expiry, null);
    }
    public void insert(UUID id, UUID product, UUID user, int quantity, Instant now, Instant expiry, UUID checkoutId) {
        jdbc.update("INSERT INTO inventory_reservations(id,product_id,user_id,quantity,status,created_at,expires_at,checkout_id) VALUES(?,?,?,?,'ACTIVE',?,?,?)",
                id, product, user, quantity, Timestamp.from(now), Timestamp.from(expiry), checkoutId);
    }
    public void end(Reservation reservation, State state, Instant now) {
        jdbc.update("UPDATE inventory_reservations SET status=?,ended_at=? WHERE id=? AND status='ACTIVE'",
                state.name(), Timestamp.from(now), reservation.id());
        if (state == State.FINALIZED) {
            jdbc.update("UPDATE inventory_items SET sold_quantity=sold_quantity+? WHERE product_id=?", reservation.quantity(), reservation.productId());
        }
    }
    public int expire(UUID product, Instant now) {
        return jdbc.update("UPDATE inventory_reservations SET status='EXPIRED',ended_at=? WHERE product_id=? AND status='ACTIVE' AND expires_at<=?",
                Timestamp.from(now), product, Timestamp.from(now));
    }
    public List<UUID> expiredProducts(int batchSize) {
        return jdbc.queryForList("SELECT product_id FROM inventory_reservations WHERE status='ACTIVE' AND expires_at<=clock_timestamp() GROUP BY product_id ORDER BY min(expires_at),product_id LIMIT ?",
                UUID.class, batchSize);
    }
}
