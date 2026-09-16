package com.ldyn.catalog.domain;

/** Only fixed identifiers may be interpolated into catalog SQL. */
public enum TaxonomyKind {
    CATEGORY("categories", "category_translations", "category_id", "product_categories"),
    COLLECTION("collections", "collection_translations", "collection_id", "product_collections");
    private final String table, translations, ownerColumn, productJoin;
    TaxonomyKind(String table, String translations, String ownerColumn, String productJoin) {
        this.table = table; this.translations = translations; this.ownerColumn = ownerColumn; this.productJoin = productJoin;
    }
    public String table() { return table; }
    public String translations() { return translations; }
    public String ownerColumn() { return ownerColumn; }
    public String productJoin() { return productJoin; }
}
