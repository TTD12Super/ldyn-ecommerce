package com.ldyn.inventory.domain;

/** Internal command outcome; no HTTP mutation endpoint is exposed in Task 011. */
public final class InventoryFailure extends RuntimeException {
    public InventoryFailure(String code) { super(code); }
}
