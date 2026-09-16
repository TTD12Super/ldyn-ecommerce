package com.ldyn.catalog.web.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.ldyn.catalog.domain.CatalogFailure;
import com.ldyn.catalog.domain.ProductInput;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ProductRequest(String sku, String slug, BigDecimal sellingPriceVnd,
        List<ProductTranslationRequest> translations, List<UUID> categoryIds, List<UUID> collectionIds) {
    @JsonAnySetter public void rejectUnknown(String key, Object value) { throw CatalogFailure.validation("request"); }
    public ProductInput toInput() {
        if (translations != null && translations.stream().anyMatch(java.util.Objects::isNull)) {
            throw CatalogFailure.validation("translations");
        }
        return new ProductInput(sku, slug, sellingPriceVnd,
                translations == null ? List.of() : translations.stream().map(ProductTranslationRequest::toDomain).toList(),
                categoryIds, collectionIds);
    }
}
