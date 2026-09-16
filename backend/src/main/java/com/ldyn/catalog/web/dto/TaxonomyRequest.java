package com.ldyn.catalog.web.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.ldyn.catalog.domain.CatalogFailure;
import com.ldyn.catalog.domain.TaxonomyInput;
import java.util.List;

public record TaxonomyRequest(String slug, List<TaxonomyTranslationRequest> translations) {
    @JsonAnySetter public void rejectUnknown(String key, Object value) { throw CatalogFailure.validation("request"); }
    public TaxonomyInput toInput() {
        if (translations != null && translations.stream().anyMatch(java.util.Objects::isNull)) {
            throw CatalogFailure.validation("translations");
        }
        return new TaxonomyInput(slug, translations == null ? List.of() : translations.stream().map(TaxonomyTranslationRequest::toDomain).toList());
    }
}
