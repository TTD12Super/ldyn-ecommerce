package com.ldyn.catalog.web.dto;

import com.ldyn.catalog.application.CatalogService.AdminProduct;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminProductResponse(UUID id, String sku, String slug, String status, BigDecimal sellingPriceVnd,
        List<ProductTranslationResponse> translations, List<UUID> categoryIds, List<UUID> collectionIds,
        Instant createdAt, Instant updatedAt) {

    public static AdminProductResponse from(AdminProduct value) {
        var product = value.product();
        var content = value.content();

        return new AdminProductResponse(product.id(), product.sku(), product.slug(), product.status().name(), product.sellingPriceVnd(),
                content.translations().stream().map(ProductTranslationResponse::from).toList(),
                List.copyOf(content.categoryIds()), List.copyOf(content.collectionIds()), product.createdAt(), product.updatedAt());
    }
}
