package com.ldyn.catalog.web.dto;

import com.ldyn.catalog.application.CatalogService.PublicProduct;
import com.ldyn.gemology.domain.ProductGemology;
import com.ldyn.gemology.web.dto.PublicProfileResponse;
import com.ldyn.gemology.web.dto.PublicJewelryResponse;
import java.util.List;
import java.util.UUID;

public record PublicProductResponse(UUID id, String sku, String slug, String status, String name,
        String description, String seoTitle, String seoDescription, PriceResponse price,
        List<PublicTaxonomyResponse> categories, List<PublicTaxonomyResponse> collections,
        PublicProfileResponse gemology, PublicJewelryResponse jewelry) {
    public static PublicProductResponse from(PublicProduct value, ProductGemology details) {
        var product = value.product().product(); var translation = value.product().translation();
        return new PublicProductResponse(product.id(), product.sku(), product.slug(), product.status().name(),
                translation.name(), translation.description(), translation.seoTitle(), translation.seoDescription(),
                PriceResponse.vnd(product.sellingPriceVnd()),
                value.categories().stream().map(PublicTaxonomyResponse::from).toList(),
                value.collections().stream().map(PublicTaxonomyResponse::from).toList(),
                PublicProfileResponse.from(details.gemology()), PublicJewelryResponse.from(details.jewelry()));
    }
}
