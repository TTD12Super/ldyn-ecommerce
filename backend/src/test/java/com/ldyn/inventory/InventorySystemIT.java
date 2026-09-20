package com.ldyn.inventory;

import com.ldyn.catalog.support.CatalogPostgresSupport;
import com.ldyn.inventory.application.InventoryService;
import com.ldyn.inventory.domain.InventoryFailure;
import com.ldyn.inventory.domain.Reservation;
import com.ldyn.inventory.domain.Reservation.State;
import com.ldyn.inventory.infrastructure.InventoryExpiryJob;
import com.ldyn.inventory.infrastructure.InventoryProperties;
import com.ldyn.inventory.infrastructure.InventoryRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import static org.assertj.core.api.Assertions.*;

/** System boundary is the internal reservation service plus actual public HTTP discovery.
 * No checkout/reservation HTTP mutation is exposed before the checkout task. */
@Timeout(30)
class InventorySystemIT extends CatalogPostgresSupport {
    @Autowired InventoryService inventory;
    @Autowired InventoryRepository repository;
    @Autowired InventoryProperties properties;
    @LocalServerPort int port;

    @Test void twoRealCustomersCompeteExpiryRestoresDiscoveryAndSaleRemovesAvailability() throws Exception {
        var admin = admin();
        UUID product = UUID.fromString(publish(admin, createProduct(admin, product("SYSTEM", "system-piece"))).get("id").asText());
        verifiedCustomer("buyer-one@example.com"); verifiedCustomer("buyer-two@example.com");
        UUID one = jdbc.queryForObject("SELECT id FROM users WHERE email='buyer-one@example.com'", UUID.class);
        UUID two = jdbc.queryForObject("SELECT id FROM users WHERE email='buyer-two@example.com'", UUID.class);
        assertThat(loggedIn("buyer-one@example.com").getPath("/api/v1/users/me").getStatus()).isEqualTo(200);
        assertThat(loggedIn("buyer-two@example.com").getPath("/api/v1/users/me").getStatus()).isEqualTo(200);
        assertCount("AVAILABLE", 0); assertCount("UNAVAILABLE", 1); // no invented stock
        inventory.initialize(product, 1);
        assertCount("AVAILABLE", 1);
        UUID keyOne = UUID.randomUUID(), keyTwo = UUID.randomUUID();
        var outcomes = InventoryIT.race(() -> attempt(keyOne, product, one), () -> attempt(keyTwo, product, two));
        assertThat(outcomes).containsExactlyInAnyOrder("ACTIVE", "INVENTORY_UNAVAILABLE");
        Reservation winner = repository.reservation(keyOne).orElseGet(() -> repository.reservation(keyTwo).orElseThrow());
        assertCount("AVAILABLE", 0); assertCount("UNAVAILABLE", 1);
        jdbc.update("UPDATE inventory_reservations SET created_at=clock_timestamp()-interval '2 minutes',expires_at=clock_timestamp()-interval '1 minute' WHERE id=?", winner.id());
        assertCount("AVAILABLE", 1); // expiry visible before background cleanup
        new InventoryExpiryJob(repository, inventory, properties).run();
        assertThat(repository.reservation(winner.id()).orElseThrow().status()).isEqualTo(State.EXPIRED);
        var sold = inventory.reserve(UUID.randomUUID(), product, two, 1);
        assertThat(inventory.finalizeReservation(sold.id(), two).status()).isEqualTo(State.FINALIZED);
        assertThat(attempt(UUID.randomUUID(), product, one)).isEqualTo("INVENTORY_UNAVAILABLE");
        assertCount("AVAILABLE", 0); assertCount("UNAVAILABLE", 1);
        // Discovery is advisory; reservation always rechecks state under a lock.
        var invalid = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/products?availability=maybe")).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(invalid.statusCode()).isEqualTo(400);
        assertThat(mapper.readTree(invalid.body()).get("code").asText()).isEqualTo("CATALOG_VALIDATION_FAILED");
        var user = loggedIn("buyer-one@example.com");
        assertThat(user.postJson("/api/v1/inventory/reservations", Map.of()).getStatus()).isEqualTo(403);
        assertThat(user.postJson("/api/v1/inventory/reservations/" + sold.id() + "/finalize", Map.of()).getStatus()).isEqualTo(403);
        jdbc.update("UPDATE products SET status='ARCHIVED' WHERE id=?", product);
        assertCount("AVAILABLE", 0); assertCount("UNAVAILABLE", 0);
    }

    private String attempt(UUID key, UUID product, UUID user) {
        try { return inventory.reserve(key, product, user, 1).status().name(); }
        catch (InventoryFailure e) { return e.getMessage(); }
    }
    private void assertCount(String availability, int count) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port
                + "/api/v1/products?locale=en&sort=sellingPriceVnd,asc&availability=" + availability)).build();
        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        var page = mapper.readTree(response.body());
        assertThat(page.get("totalElements").asInt()).isEqualTo(count);
        assertThat(page.get("items")).hasSize(count);
        assertThat(response.body()).doesNotContain("userId", "expiresAt", "sold_quantity", "inventory_reservations");
    }
}
