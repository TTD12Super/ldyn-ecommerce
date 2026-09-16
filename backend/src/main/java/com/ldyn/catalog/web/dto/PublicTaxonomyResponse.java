package com.ldyn.catalog.web.dto;

import com.ldyn.catalog.infrastructure.CatalogRepository.LocalizedTaxonomy;
import java.util.UUID;

public record PublicTaxonomyResponse(UUID id, String slug, String name, String description) {
    public static PublicTaxonomyResponse from(LocalizedTaxonomy value) {
        return new PublicTaxonomyResponse(value.taxonomy().id(), value.taxonomy().slug(), value.translation().name(), value.translation().description());
    }
}
