package com.ldyn.catalog.web.dto;

import com.ldyn.catalog.domain.TaxonomyTranslation;

public record TaxonomyTranslationResponse(String locale, String name, String description) {
    public static TaxonomyTranslationResponse from(TaxonomyTranslation value) {
        return new TaxonomyTranslationResponse(value.locale(), value.name(), value.description());
    }
}
