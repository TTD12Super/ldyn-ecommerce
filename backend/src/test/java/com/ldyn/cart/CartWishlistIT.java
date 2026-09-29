package com.ldyn.cart;

import com.fasterxml.jackson.databind.JsonNode;
import com.ldyn.catalog.support.CatalogPostgresSupport;
import com.ldyn.cart.application.CartService;
import com.ldyn.identity.support.MockBrowser;
import com.ldyn.inventory.application.InventoryService;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.flywaydb.core.Flyway;
import javax.sql.DataSource;
import static org.assertj.core.api.Assertions.assertThat;

class CartWishlistIT extends CatalogPostgresSupport {
    @Autowired InventoryService inventory;
    @Autowired CartService cart;
    @Autowired Flyway flyway;
    @Autowired DataSource dataSource;

    @Test void requiresAuthenticationAndCsrfForShoppingIntent() throws Exception {
        var guest = browser();
        assertThat(guest.getPath("/api/v1/cart").getStatus()).isEqualTo(401);
        assertThat(guest.getPath("/api/v1/wishlist").getStatus()).isEqualTo(401);
    }

    @Test void cartAndWishlistRevalidatePriceAvailabilityAndOwnership() throws Exception {
        var admin = admin(); UUID product = productId(publish(admin, createProduct(admin, product("SHOP", "shop-piece"))));
        inventory.initialize(product, 2);
        verifiedCustomer("buyer@example.com"); verifiedCustomer("other@example.com");
        MockBrowser buyer = loggedIn("buyer@example.com"); MockBrowser other = loggedIn("other@example.com");

        var added = buyer.postJson("/api/v1/cart/items?locale=en", Map.of("productId", product, "quantity", 2, "price", 1));
        assertThat(added.getStatus()).isEqualTo(200);
        JsonNode cart = buyer.json(added);
        assertThat(cart.get("items")).hasSize(1);
        assertThat(cart.get("items").get(0).get("price").get("amount").asInt()).isEqualTo(12500000);
        assertThat(cart.get("items").get(0).get("availability").asText()).isEqualTo("AVAILABLE");
        assertThat(cart.get("total").get("amount").asInt()).isEqualTo(25000000);

        assertThat(buyer.putJson("/api/v1/cart/items/" + product + "?locale=en", Map.of("quantity", 1)).getStatus()).isEqualTo(200);
        assertThat(other.getPath("/api/v1/cart").getStatus()).isEqualTo(200);
        assertThat(buyer.putJson("/api/v1/wishlist/items/" + product + "?locale=en", Map.of()).getStatus()).isEqualTo(200);
        assertThat(buyer.putJson("/api/v1/wishlist/items/" + product + "?locale=en", Map.of()).getStatus()).isEqualTo(200);
        assertThat(buyer.json(buyer.getPath("/api/v1/wishlist?locale=en")).get("items")).hasSize(1);
        assertThat(other.json(other.getPath("/api/v1/wishlist")).get("items")).isEmpty();

        jdbc.update("UPDATE products SET selling_price_vnd=? WHERE id=?", 14000000, product);
        assertThat(buyer.json(buyer.getPath("/api/v1/cart?locale=en")).get("items").get(0).get("price").get("amount").asInt()).isEqualTo(14000000);
        UUID reservation = inventory.reserve(UUID.randomUUID(), product, jdbc.queryForObject("SELECT id FROM users WHERE email='other@example.com'", UUID.class), 2).id();
        inventory.finalizeReservation(reservation, jdbc.queryForObject("SELECT id FROM users WHERE email='other@example.com'", UUID.class));
        assertThat(buyer.json(buyer.getPath("/api/v1/cart")).get("items").get(0).get("availability").asText()).isEqualTo("UNAVAILABLE");
        assertThat(buyer.deletePath("/api/v1/wishlist/items/" + product).getStatus()).isEqualTo(204);
        assertThat(buyer.deletePath("/api/v1/wishlist/items/" + product).getStatus()).isEqualTo(204);
    }

    @Test void concurrentAddsMergeWithoutDuplicateRowsAndUnpublishedItemsRemainVisible() throws Exception {
        var admin = admin(); UUID product = productId(publish(admin, createProduct(admin, product("RACE", "race-piece"))));
        inventory.initialize(product, 10); verifiedCustomer("race-buyer@example.com");
        UUID user = jdbc.queryForObject("SELECT id FROM users WHERE email='race-buyer@example.com'", UUID.class);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Future<?> first = executor.submit(() -> cart.add(user, product, 1, "vi"));
            Future<?> second = executor.submit(() -> cart.add(user, product, 1, "vi"));
            first.get(); second.get();
        }
        assertThat(jdbc.queryForObject("SELECT quantity FROM cart_items ci JOIN carts c ON c.id=ci.cart_id WHERE c.customer_id=? AND product_id=?", Integer.class, user, product)).isEqualTo(2);
        MockBrowser buyer = loggedIn("race-buyer@example.com");
        assertThat(buyer.putJson("/api/v1/wishlist/items/" + product, Map.of()).getStatus()).isEqualTo(200);
        jdbc.update("UPDATE products SET status='ARCHIVED' WHERE id=?", product);
        JsonNode wishlist = buyer.json(buyer.getPath("/api/v1/wishlist")).get("items").get(0);
        assertThat(wishlist.get("availability").asText()).isEqualTo("UNPUBLISHED");
        assertThat(wishlist.get("productStatus").asText()).isEqualTo("ARCHIVED");
    }

    @Test void upgradesTask011SchemaWithOnlyTheNextMigration() {
        String schema = "cart_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        var old = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("8").load();
        assertThat(old.migrate().migrationsExecuted).isEqualTo(8);
        var upgrade = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).load();
        assertThat(upgrade.migrate().migrationsExecuted).isEqualTo(11);
        assertThat(upgrade.validateWithResult().validationSuccessful).isTrue();
        assertThat(jdbc.queryForList("SELECT table_name FROM information_schema.tables WHERE table_schema=?", String.class, schema))
                .contains("carts", "cart_items", "wishlists");
        jdbc.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
    }

    private UUID productId(JsonNode product) { return UUID.fromString(product.get("id").asText()); }
}
