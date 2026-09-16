package com.ldyn.catalog.domain;

import java.util.List;

public record TaxonomyInput(String slug, List<TaxonomyTranslation> translations) {
    public TaxonomyInput {
        slug = CatalogRules.slug(slug);
        translations = translations == null ? List.of() : List.copyOf(translations);
        CatalogRules.translations(translations.stream().map(TaxonomyTranslation::locale).toList(), true);
    }
}
