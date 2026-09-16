package com.ldyn.catalog.web.dto;

import com.ldyn.catalog.application.CatalogService.AdminTaxonomy;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminTaxonomyResponse(UUID id, String slug, List<TaxonomyTranslationResponse> translations, Instant createdAt, Instant updatedAt) {
    public static AdminTaxonomyResponse from(AdminTaxonomy value) {
        return new AdminTaxonomyResponse(value.taxonomy().id(), value.taxonomy().slug(),
                value.translations().stream().map(TaxonomyTranslationResponse::from).toList(), value.taxonomy().createdAt(), value.taxonomy().updatedAt());
    }
}
