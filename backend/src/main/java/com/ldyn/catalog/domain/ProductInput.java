package com.ldyn.catalog.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ProductInput(String sku, String slug, BigDecimal sellingPriceVnd,
    List<ProductTranslation> translations, List<UUID> categoryIds, List<UUID> collectionIds,
    ProductDiscoveryInput discovery) {
    public ProductInput(String sku, String slug, BigDecimal sellingPriceVnd,
            List<ProductTranslation> translations, List<UUID> categoryIds, List<UUID> collectionIds) {
        this(sku, slug, sellingPriceVnd, translations, categoryIds, collectionIds, null);
    }
    public ProductInput {
        sku = CatalogRules.requiredText(sku, 64, "sku");
        slug = CatalogRules.slug(slug);
        sellingPriceVnd = CatalogRules.price(sellingPriceVnd);
        translations = translations == null ? List.of() : List.copyOf(translations);
        CatalogRules.translations(translations.stream().map(ProductTranslation::locale).toList(), false);
        categoryIds = CatalogRules.references(categoryIds, "categoryIds");
        collectionIds = CatalogRules.references(collectionIds, "collectionIds");
    }
}
