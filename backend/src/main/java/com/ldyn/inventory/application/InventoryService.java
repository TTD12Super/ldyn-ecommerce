package com.ldyn.inventory.application;

import com.ldyn.inventory.domain.InventoryFailure;
import com.ldyn.inventory.domain.Reservation;
import com.ldyn.inventory.domain.Reservation.State;
import com.ldyn.inventory.infrastructure.InventoryProperties;
import com.ldyn.inventory.infrastructure.InventoryRepository;
import java.util.UUID;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

/** Trusted server-side commands. Future adapters must authorize stock changes and verified settlement. */
@Service
public class InventoryService {
    private final InventoryRepository repository;
    private final InventoryProperties properties;
    public InventoryService(InventoryRepository repository, InventoryProperties properties) {
        this.repository = repository; this.properties = properties;
    }

    @Transactional
    public void initialize(UUID product, int quantity) {
        if (quantity < 0) throw new InventoryFailure("INVALID_QUANTITY");
        repository.lockProduct(product);
        if (repository.lockItem(product).isPresent()) throw new InventoryFailure("INVENTORY_ALREADY_INITIALIZED");
        repository.initialize(product, quantity);
    }

    @Transactional
    public void setEnabled(UUID product, boolean enabled) {
        repository.lockProduct(product);
        repository.lockItem(product).orElseThrow(() -> new InventoryFailure("INVENTORY_NOT_FOUND"));
        repository.enabled(product, enabled);
    }

    @Transactional
    public Reservation reserve(UUID requestId, UUID product, UUID user, int quantity) {
        if (requestId == null || product == null || user == null || quantity <= 0) throw new InventoryFailure("INVALID_RESERVATION");
        boolean published = repository.lockProduct(product);
        var item = repository.lockItem(product).orElseThrow(() -> new InventoryFailure("INVENTORY_UNAVAILABLE"));
        var now = repository.now(); // Read time after waiting for locks, never transaction-start time.
        repository.expire(product, now);
        var existing = repository.reservation(requestId);
        if (existing.isPresent()) {
            var previous = existing.get();
            if (!previous.productId().equals(product) || !previous.userId().equals(user) || previous.quantity() != quantity) {
                throw new InventoryFailure("RESERVATION_KEY_CONFLICT");
            }
            return previous; // Same request never extends expiry or allocates stock twice.
        }
        if (!published || !item.enabled() || quantity > (long) item.quantity() - item.soldQuantity() - repository.held(product, now)) {
            throw new InventoryFailure("INVENTORY_UNAVAILABLE");
        }
        try { repository.insert(requestId, product, user, quantity, now, now.plus(properties.reservationTtl())); }
        catch (DuplicateKeyException conflict) { throw new InventoryFailure("RESERVATION_KEY_CONFLICT"); }
        return repository.reservation(requestId).orElseThrow();
    }

    /** Reserves one checkout line using the caller's common expiry instant. The product lock order is owned by checkout. */
    @Transactional
    public Reservation reserveForCheckout(UUID requestId, UUID checkoutId, UUID product, UUID user, int quantity, Instant expiry) {
        if (requestId == null || checkoutId == null || product == null || user == null || quantity <= 0 || expiry == null) {
            throw new InventoryFailure("INVALID_RESERVATION");
        }
        boolean published = repository.lockProduct(product);
        var item = repository.lockItem(product).orElseThrow(() -> new InventoryFailure("INVENTORY_UNAVAILABLE"));
        var now = repository.now();
        repository.expire(product, now);
        var existing = repository.reservation(requestId);
        if (existing.isPresent()) return existing.get();
        if (!published || !item.enabled() || !expiry.isAfter(now)
                || quantity > (long) item.quantity() - item.soldQuantity() - repository.held(product, now)) {
            throw new InventoryFailure("INVENTORY_UNAVAILABLE");
        }
        try {
            repository.insert(requestId, product, user, quantity, now, expiry, checkoutId);
        } catch (DuplicateKeyException conflict) {
            throw new InventoryFailure("RESERVATION_KEY_CONFLICT");
        }
        return repository.reservation(requestId).orElseThrow();
    }

    @Transactional
    public Reservation release(UUID id, UUID user) { return transition(id, user, State.RELEASED); }

    /** Only a trusted future payment/order service may call this after verified settlement. */
    @Transactional
    public Reservation finalizeReservation(UUID id, UUID user) { return transition(id, user, State.FINALIZED); }

    private Reservation transition(UUID id, UUID user, State requested) {
        var reference = repository.reservation(id).orElseThrow(() -> new InventoryFailure("RESERVATION_NOT_FOUND"));
        if (!reference.userId().equals(user)) throw new InventoryFailure("RESERVATION_NOT_FOUND");
        boolean published = repository.lockProduct(reference.productId());
        var item = repository.lockItem(reference.productId()).orElseThrow();
        var current = repository.reservation(id).orElseThrow();
        var now = repository.now();
        var next = current.transition(requested, now);
        if (current.status() == State.ACTIVE && next != State.ACTIVE) {
            if (next == State.FINALIZED && (!published || !item.enabled())) throw new InventoryFailure("INVENTORY_UNAVAILABLE");
            repository.end(current, next, now);
        }
        return repository.reservation(id).orElseThrow();
    }

    @Transactional
    public int expire(UUID product) {
        repository.lockProduct(product);
        repository.lockItem(product).orElseThrow(() -> new InventoryFailure("INVENTORY_NOT_FOUND"));
        return repository.expire(product, repository.now());
    }
}
