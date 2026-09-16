package com.ldyn.catalog.web.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.ldyn.catalog.domain.CatalogFailure;
import com.ldyn.catalog.domain.TaxonomyTranslation;

public record TaxonomyTranslationRequest(String locale, String name, String description) {
    @JsonAnySetter public void rejectUnknown(String key, Object value) { throw CatalogFailure.validation("request"); }
    public TaxonomyTranslation toDomain() { return new TaxonomyTranslation(locale, name, description); }
}
