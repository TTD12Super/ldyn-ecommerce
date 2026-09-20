package com.ldyn.catalog.web.dto;

import com.ldyn.catalog.infrastructure.CatalogRepository.LocalizedProduct;
import java.util.UUID;

public record PublicProductSummary(UUID id, String sku, String slug, String status, String name, PriceResponse price,
        String availability, java.util.Map<String,Object> primaryMedia) {
    public static PublicProductSummary from(LocalizedProduct value) {
        var product = value.product();
        return from(value, null);
    }
    public static PublicProductSummary from(LocalizedProduct value, java.util.Map<String,Object> media) {
        var product = value.product();
        return new PublicProductSummary(product.id(), product.sku(), product.slug(), product.status().name(),
                value.translation().name(), PriceResponse.vnd(product.sellingPriceVnd()), value.availability(), media);
    }
}
