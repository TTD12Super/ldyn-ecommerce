package com.ldyn.catalog.web.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.ldyn.catalog.domain.CatalogFailure;
import com.ldyn.catalog.domain.ProductTranslation;

public record ProductTranslationRequest(String locale, String name, String description, String seoTitle, String seoDescription) {
    @JsonAnySetter public void rejectUnknown(String key, Object value) { throw CatalogFailure.validation("request"); }
    public ProductTranslation toDomain() { return new ProductTranslation(locale, name, description, seoTitle, seoDescription); }
}
