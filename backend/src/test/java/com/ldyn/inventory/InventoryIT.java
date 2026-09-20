package com.ldyn.inventory;

import com.ldyn.catalog.support.CatalogPostgresSupport;
import com.ldyn.inventory.application.InventoryService;
import com.ldyn.inventory.domain.InventoryFailure;
import com.ldyn.inventory.domain.Reservation;
import com.ldyn.inventory.domain.Reservation.State;
import com.ldyn.inventory.infrastructure.InventoryExpiryJob;
import com.ldyn.inventory.infrastructure.InventoryProperties;
import com.ldyn.inventory.infrastructure.InventoryRepository;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static org.assertj.core.api.Assertions.*;

@Timeout(30)
class InventoryIT extends CatalogPostgresSupport {
    @Autowired InventoryService inventory;
    @Autowired InventoryRepository repository;
    @Autowired InventoryProperties properties;
    @Autowired PlatformTransactionManager transactions;
    @Autowired DataSource dataSource;
    UUID productId, first, second;

    @BeforeEach void stock() throws Exception {
        var admin = admin();
        productId = UUID.fromString(publish(admin, createProduct(admin, product("UNIQUE", "unique"))).get("id").asText());
        first = jdbc.queryForObject("SELECT id FROM users WHERE email='catalog-admin@example.com'", UUID.class);
        verifiedCustomer("second@example.com");
        second = jdbc.queryForObject("SELECT id FROM users WHERE email='second@example.com'", UUID.class);
        inventory.initialize(productId, 1);
    }

    @Test void twoCustomersCompeteForOneUnitWithoutOverselling() throws Exception {
        var results = race(() -> tryReserve(first), () -> tryReserve(second));
        assertThat(results).containsExactlyInAnyOrder("ACTIVE", "INVENTORY_UNAVAILABLE");
        assertThat(repository.held(productId, repository.now())).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM inventory_reservations", Integer.class)).isEqualTo(1);
    }

    @Test void retryReturnsOriginalReservationAndNeverExtendsIt() throws Exception {
        UUID key = UUID.randomUUID();
        var results = race(() -> inventory.reserve(key, productId, first, 1), () -> inventory.reserve(key, productId, first, 1));
        assertThat(results.get(0)).isEqualTo(results.get(1));
        assertThat(Duration.between(results.get(0).createdAt(), results.get(0).expiresAt())).isEqualTo(properties.reservationTtl());
        assertThatThrownBy(() -> inventory.reserve(key, productId, second, 1)).hasMessage("RESERVATION_KEY_CONFLICT");
        inventory.release(key, first);
        assertThat(inventory.reserve(key, productId, first, 1).status()).isEqualTo(State.RELEASED);
        assertThat(repository.held(productId, repository.now())).isZero();
    }

    @Test void finalizationIsIdempotentAndSoldStockCannotBeReserved() {
        var held = reserve();
        assertThat(inventory.finalizeReservation(held.id(), first).status()).isEqualTo(State.FINALIZED);
        assertThat(inventory.finalizeReservation(held.id(), first).status()).isEqualTo(State.FINALIZED);
        assertThat(inventory.release(held.id(), first).status()).isEqualTo(State.FINALIZED);
        assertThat(tryReserve(second)).isEqualTo("INVENTORY_UNAVAILABLE");
        assertThat(repository.lockItem(productId).orElseThrow().soldQuantity()).isEqualTo(1);
    }

    @Test void expiryWorkerAndLazyExpiryReleaseAvailability() {
        var held = reserve(); expireInDatabase(held.id());
        new InventoryExpiryJob(repository, inventory, properties).run();
        assertThat(repository.reservation(held.id()).orElseThrow().status()).isEqualTo(State.EXPIRED);
        assertThat(inventory.finalizeReservation(held.id(), first).status()).isEqualTo(State.EXPIRED);
        var next = inventory.reserve(UUID.randomUUID(), productId, second, 1);
        expireInDatabase(next.id());
        assertThat(reserve().status()).isEqualTo(State.ACTIVE);
        assertThat(repository.reservation(next.id()).orElseThrow().status()).isEqualTo(State.EXPIRED);
    }

    @Test void releaseAndFinalizeRaceHasExactlyOneTerminalOutcome() throws Exception {
        var held = reserve();
        var results = race(() -> inventory.release(held.id(), first), () -> inventory.finalizeReservation(held.id(), first));
        assertThat(results.get(0).status()).isEqualTo(results.get(1).status()).isIn(State.RELEASED, State.FINALIZED);
        int sold = results.get(0).status() == State.FINALIZED ? 1 : 0;
        assertThat(repository.lockItem(productId).orElseThrow().soldQuantity()).isEqualTo(sold);
        assertThat(repository.held(productId, repository.now())).isZero();
    }

    @Test void expiryFinalizeAndNewReserveRaceCannotSellExpiredHold() throws Exception {
        var held = reserve(); expireInDatabase(held.id());
        race(() -> { inventory.expire(productId); return "expired"; }, () -> {
            assertThat(inventory.finalizeReservation(held.id(), first).status()).isEqualTo(State.EXPIRED);
            return tryReserve(second);
        });
        assertThat(repository.lockItem(productId).orElseThrow().soldQuantity()).isZero();
        assertThat(repository.held(productId, repository.now())).isEqualTo(1);
    }

    @Test void timeIsReadAfterLockWaitAndRollbackRestoresAllChanges() throws Exception {
        var held = reserve();
        var productLocked = new CountDownLatch(1);
        var contenderStarted = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var locked = pool.submit(() -> new TransactionTemplate(transactions).execute(status -> {
                repository.lockProduct(productId);
                productLocked.countDown();
                await(contenderStarted);
                jdbc.update("UPDATE inventory_reservations SET expires_at=clock_timestamp() WHERE id=?", held.id());
                return null;
            }));
            var finish = pool.submit(() -> {
                await(productLocked);
                return new TransactionTemplate(transactions).execute(status -> {
                    jdbc.queryForObject("SELECT CURRENT_TIMESTAMP", java.time.OffsetDateTime.class);
                    contenderStarted.countDown();
                    return inventory.finalizeReservation(held.id(), first);
                });
            });
            locked.get(10, TimeUnit.SECONDS);
            assertThat(finish.get(10, TimeUnit.SECONDS).status()).isEqualTo(State.EXPIRED);
        }
        var tx = new TransactionTemplate(transactions);
        UUID key = UUID.randomUUID();
        assertThatThrownBy(() -> tx.execute(status -> {
            inventory.reserve(key, productId, first, 1);
            inventory.finalizeReservation(key, first);
            throw new IllegalStateException("rollback");
        })).hasMessage("rollback");
        assertThat(repository.reservation(key)).isEmpty();
        assertThat(repository.lockItem(productId).orElseThrow().soldQuantity()).isZero();
        assertThat(tryReserve(second)).isEqualTo("ACTIVE");
    }

    @Test void rejectsInvalidQuantityUnpublishedDisabledAndWrongOwner() {
        assertThatThrownBy(() -> inventory.reserve(UUID.randomUUID(), productId, first, 0)).hasMessage("INVALID_RESERVATION");
        assertThatThrownBy(() -> inventory.reserve(UUID.randomUUID(), productId, first, 2)).hasMessage("INVENTORY_UNAVAILABLE");
        var held = reserve();
        assertThatThrownBy(() -> inventory.release(held.id(), second)).hasMessage("RESERVATION_NOT_FOUND");
        assertThatThrownBy(() -> inventory.finalizeReservation(held.id(), second)).hasMessage("RESERVATION_NOT_FOUND");
        inventory.setEnabled(productId, false);
        assertThatThrownBy(() -> inventory.finalizeReservation(held.id(), first)).hasMessage("INVENTORY_UNAVAILABLE");
        inventory.release(held.id(), first);
        assertThat(tryReserve(second)).isEqualTo("INVENTORY_UNAVAILABLE");
        inventory.setEnabled(productId, true);
        for (String state : List.of("DRAFT", "ARCHIVED")) {
            jdbc.update("UPDATE products SET status=? WHERE id=?", state, productId);
            assertThat(tryReserve(second)).isEqualTo("INVENTORY_UNAVAILABLE");
        }
        assertThatThrownBy(() -> jdbc.update("UPDATE inventory_items SET sold_quantity=2 WHERE product_id=?", productId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test void zeroQuantityInventoryIsExplicitlyUnavailable() {
        jdbc.update("UPDATE inventory_items SET quantity=0 WHERE product_id=?", productId);
        assertThat(tryReserve(second)).isEqualTo("INVENTORY_UNAVAILABLE");
        assertThat(repository.lockItem(productId).orElseThrow().quantity()).isZero();
    }

    @Test void upgradesV7WithoutInventingStockAndValidatesV8() {
        String schema = "inventory_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        try {
            Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("7").load().migrate();
            jdbc.update("INSERT INTO " + schema + ".products(id,sku,slug,status,selling_price_vnd) VALUES(?,'PREVIOUS','previous','PUBLISHED',1)", UUID.randomUUID());
            var upgrade = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("8").load();
            assertThat(upgrade.migrate().migrationsExecuted).isEqualTo(1);
            assertThat(upgrade.validateWithResult().validationSuccessful).isTrue();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM " + schema + ".inventory_items", Integer.class)).isZero();
        } finally { jdbc.execute("DROP SCHEMA " + schema + " CASCADE"); }
    }

    @Test void conflictingGlobalRequestKeyCannotAllocateDifferentProducts() throws Exception {
        var admin = loggedIn("catalog-admin@example.com");
        UUID other = UUID.fromString(publish(admin, createProduct(admin, product("OTHER", "other"))).get("id").asText());
        inventory.initialize(other, 1);
        UUID key = UUID.randomUUID();
        var results = race(() -> reserveOutcome(key, productId), () -> reserveOutcome(key, other));
        assertThat(results).containsExactlyInAnyOrder("ACTIVE", "RESERVATION_KEY_CONFLICT");
        assertThat(repository.held(productId, repository.now()) + repository.held(other, repository.now())).isEqualTo(1);
    }

    private String reserveOutcome(UUID key, UUID product) {
        try { return inventory.reserve(key, product, first, 1).status().name(); }
        catch (InventoryFailure failure) { return failure.getMessage(); }
    }

    @Test void partialStockRemainsReservableAndForeignKeyFailureRollsBack() {
        jdbc.update("UPDATE inventory_items SET quantity=3 WHERE product_id=?", productId);
        var firstHold = inventory.reserve(UUID.randomUUID(), productId, first, 2);
        assertThatThrownBy(() -> inventory.reserve(UUID.randomUUID(), productId, second, 2)).hasMessage("INVENTORY_UNAVAILABLE");
        UUID invalidKey = UUID.randomUUID();
        assertThatThrownBy(() -> inventory.reserve(invalidKey, productId, UUID.randomUUID(), 1))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(repository.reservation(invalidKey)).isEmpty();
        var last = inventory.reserve(UUID.randomUUID(), productId, second, 1);
        inventory.finalizeReservation(firstHold.id(), first);
        inventory.release(last.id(), second);
        assertThat(repository.lockItem(productId).orElseThrow().soldQuantity()).isEqualTo(2);
        assertThat(tryReserve(second)).isEqualTo("ACTIVE");
    }

    static void await(CountDownLatch latch) {
        try { if (!latch.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Latch timeout"); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException(e); }
    }

    Reservation reserve() { return inventory.reserve(UUID.randomUUID(), productId, first, 1); }
    String tryReserve(UUID user) {
        try { return inventory.reserve(UUID.randomUUID(), productId, user, 1).status().name(); }
        catch (InventoryFailure failure) { return failure.getMessage(); }
    }
    void expireInDatabase(UUID id) {
        jdbc.update("UPDATE inventory_reservations SET created_at=?,expires_at=? WHERE id=?",
                Timestamp.from(Instant.now().minusSeconds(120)), Timestamp.from(Instant.now().minusSeconds(1)), id);
    }
    static void await(CyclicBarrier barrier) {
        try { barrier.await(10, TimeUnit.SECONDS); } catch (Exception e) { throw new IllegalStateException(e); }
    }
    static <T> List<T> race(Callable<T> first, Callable<T> second) throws Exception {
        var barrier = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var one = pool.submit(() -> { await(barrier); return first.call(); });
            var two = pool.submit(() -> { await(barrier); return second.call(); });
            return List.of(one.get(15, TimeUnit.SECONDS), two.get(15, TimeUnit.SECONDS));
        }
    }
}
