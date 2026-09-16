package com.ldyn.catalog.web.dto;

import com.ldyn.catalog.domain.ProductTranslation;

public record ProductTranslationResponse(String locale, String name, String description, String seoTitle, String seoDescription) {
    public static ProductTranslationResponse from(ProductTranslation value) {
        return new ProductTranslationResponse(value.locale(), value.name(), value.description(), value.seoTitle(), value.seoDescription());
    }
}
