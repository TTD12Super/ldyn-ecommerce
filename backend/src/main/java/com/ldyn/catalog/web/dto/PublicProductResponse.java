package com.ldyn.catalog.web.dto;

import com.ldyn.catalog.application.CatalogService.PublicProduct;
import com.ldyn.gemology.domain.ProductGemology;
import com.ldyn.gemology.web.dto.PublicProfileResponse;
import com.ldyn.gemology.web.dto.PublicJewelryResponse;
import java.util.List;
import java.util.UUID;
import com.ldyn.media.domain.MediaViews;
import com.ldyn.media.application.MediaService;
import com.ldyn.certificate.domain.CertificateRecord;

public record PublicProductResponse(UUID id, String sku, String slug, String status, String name,
        String description, String seoTitle, String seoDescription, PriceResponse price, String availability,
        List<PublicTaxonomyResponse> categories, List<PublicTaxonomyResponse> collections,
        PublicProfileResponse gemology, PublicJewelryResponse jewelry, List<java.util.Map<String,Object>> media,
        List<CertificateRecord> certificates, java.util.Map<UUID,List<java.util.Map<String,Object>>> certificateAssets) {
    public static PublicProductResponse from(PublicProduct value, ProductGemology details,
            List<java.util.Map<String,Object>> media, List<CertificateRecord> certificates,
            java.util.Map<UUID,List<java.util.Map<String,Object>>> certificateAssets) {
        var product = value.product().product(); var translation = value.product().translation();
        return new PublicProductResponse(product.id(), product.sku(), product.slug(), product.status().name(),
                translation.name(), translation.description(), translation.seoTitle(), translation.seoDescription(),
                PriceResponse.vnd(product.sellingPriceVnd()), value.product().availability(),
                value.categories().stream().map(PublicTaxonomyResponse::from).toList(),
                value.collections().stream().map(PublicTaxonomyResponse::from).toList(),
                PublicProfileResponse.from(details.gemology()), PublicJewelryResponse.from(details.jewelry()), media, certificates, certificateAssets);
    }
}
