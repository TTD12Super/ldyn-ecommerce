package com.ldyn.catalog.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class CatalogRules {
    private CatalogRules() { }
    public static String locale(String value) {
        if (!Set.of("vi", "en").contains(value == null ? "" : value)) {
            throw new CatalogFailure(400, "UNSUPPORTED_LOCALE", "Supported catalog locales are vi and en");
        }
        return value;
    }
    public static String slug(String value) {
        if (value == null || value.length() > 160 || !value.matches("[a-z0-9]+(?:-[a-z0-9]+)*")) {
            throw CatalogFailure.validation("slug");
        }
        return value;
    }
    public static String requiredText(String value, int maximum, String field) {
        if (value == null || value.isBlank() || value.length() > maximum) throw CatalogFailure.validation(field);
        return value.strip();
    }
    public static String optionalText(String value, int maximum, String field) {
        if (value == null) return "";
        if (value.length() > maximum) throw CatalogFailure.validation(field);
        return value.strip();
    }
    public static BigDecimal price(BigDecimal value) {
        if (value == null || value.signum() <= 0) throw CatalogFailure.validation("sellingPriceVnd");
        try {
            BigDecimal whole = value.setScale(0, RoundingMode.UNNECESSARY);
            // Whole VND, exact both in PostgreSQL NUMERIC(15,0) and JavaScript JSON consumers.
            if (whole.precision() > 15) throw CatalogFailure.validation("sellingPriceVnd");
            return whole;
        } catch (ArithmeticException exception) {
            throw CatalogFailure.validation("sellingPriceVnd");
        }
    }
    public static List<UUID> references(List<UUID> values, String field) {
        if (values == null) return List.of();
        if (values.size() > 50 || values.stream().anyMatch(java.util.Objects::isNull)
                || new HashSet<>(values).size() != values.size()) throw CatalogFailure.validation(field);
        return List.copyOf(values);
    }
    public static void translations(List<String> locales, boolean bilingual) {
        if (locales.size() > 2 || new HashSet<>(locales).size() != locales.size()
                || (bilingual && !new HashSet<>(locales).equals(Set.of("vi", "en")))) {
            throw CatalogFailure.validation("translations");
        }
    }
    public static void requirePublishable(List<ProductTranslation> translations) {
        translations(translations.stream().map(ProductTranslation::locale).toList(), true);
        if (translations.stream().anyMatch(translation -> translation.description().isBlank())) {
            throw CatalogFailure.validation("translations.description");
        }
    }
}
