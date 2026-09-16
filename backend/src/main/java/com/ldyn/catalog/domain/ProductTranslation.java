package com.ldyn.catalog.domain;

public record ProductTranslation(String locale, String name, String description, String seoTitle, String seoDescription) {
    public ProductTranslation {
        locale = CatalogRules.locale(locale);
        name = CatalogRules.requiredText(name, 200, "translations.name");
        description = CatalogRules.optionalText(description, 10000, "translations.description");
        seoTitle = CatalogRules.optionalText(seoTitle, 200, "translations.seoTitle");
        seoDescription = CatalogRules.optionalText(seoDescription, 500, "translations.seoDescription");
    }
}
