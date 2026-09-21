package com.ldyn.catalog.web.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.ldyn.catalog.domain.CatalogFailure;
import com.ldyn.catalog.domain.ProductInput;
import com.ldyn.catalog.domain.ProductDiscoveryInput;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ProductRequest(String sku, String slug, BigDecimal sellingPriceVnd,
        List<ProductTranslationRequest> translations, List<UUID> categoryIds, List<UUID> collectionIds,
        DiscoveryRequest discovery) {
    @JsonAnySetter public void rejectUnknown(String key, Object value) { throw CatalogFailure.validation("request"); }
    public ProductInput toInput() {
        if (translations != null && translations.stream().anyMatch(java.util.Objects::isNull)) {
            throw CatalogFailure.validation("translations");
        }
        return new ProductInput(sku, slug, sellingPriceVnd,
                translations == null ? List.of() : translations.stream().map(ProductTranslationRequest::toDomain).toList(),
                categoryIds, collectionIds, discovery == null ? null : discovery.toInput());
    }
    public record DiscoveryRequest(String gemstoneType, String productType, List<String> grades, List<String> colors,
            List<String> origins, List<String> treatments) {
        public ProductDiscoveryInput toInput() {
            return ProductDiscoveryInput.of(gemstoneType, productType,
                    grades == null ? java.util.Set.of() : new java.util.LinkedHashSet<>(grades),
                    colors == null ? java.util.Set.of() : new java.util.LinkedHashSet<>(colors),
                    origins == null ? java.util.Set.of() : new java.util.LinkedHashSet<>(origins),
                    treatments == null ? java.util.Set.of() : new java.util.LinkedHashSet<>(treatments));
        }
    }
}
