package com.ldyn.cart;

import com.ldyn.catalog.support.CatalogPostgresSupport;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import com.ldyn.inventory.application.InventoryService;
import static org.assertj.core.api.Assertions.assertThat;

class CartBrowserE2E extends CatalogPostgresSupport {
    @LocalServerPort int port;
    @Autowired InventoryService inventory;

    @Test @Timeout(150)
    void browserPersistsCartWishlistAndCompareSelection() throws Exception {
        var admin = admin();
        UUID product = UUID.fromString(publish(admin, createProduct(admin, product("CART-BROWSER", "cart-browser-piece"))).get("id").asText());
        jdbc.update("UPDATE product_translations SET name=? WHERE product_id=? AND locale='vi'", "Vòng ngọc trình duyệt", product);
        inventory.initialize(product, 2);
        verifiedCustomer("cart-browser@example.com");
        Path log = Path.of("target", "cart-browser.log");
        Process process = new ProcessBuilder(System.getenv().getOrDefault("LDYN_NODE_BIN", "node"),
                Path.of("..", "e2e", "cart-browser-smoke.mjs").toAbsolutePath().toString(), "http://localhost:" + port)
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertThat(process.waitFor(130, TimeUnit.SECONDS)).isTrue();
            assertThat(process.exitValue()).as("Browser output: %s", Files.readString(log)).isZero();
            assertThat(Files.readString(log)).contains("PASS: cart wishlist compare browser flow");
        } finally { process.destroyForcibly(); }
    }
}
