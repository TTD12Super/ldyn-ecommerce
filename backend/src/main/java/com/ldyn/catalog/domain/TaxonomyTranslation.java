package com.ldyn.catalog.domain;

public record TaxonomyTranslation(String locale, String name, String description) {
    public TaxonomyTranslation {
        locale = CatalogRules.locale(locale);
        name = CatalogRules.requiredText(name, 200, "translations.name");
        description = CatalogRules.optionalText(description, 2000, "translations.description");
    }
}
