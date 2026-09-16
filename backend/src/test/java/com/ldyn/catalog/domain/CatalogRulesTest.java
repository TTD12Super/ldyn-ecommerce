package com.ldyn.catalog.domain;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogRulesTest {
    @Test
    void acceptsOnlyLowercaseKebabSlugs() {
        assertThat(CatalogRules.slug("jade-bangle-001")).isEqualTo("jade-bangle-001");
        for (String slug : new String[]{"", "Upper-case", "two words", "a--b", "-start", "end-", "x".repeat(161)}) {
            assertThatThrownBy(() -> CatalogRules.slug(slug)).isInstanceOf(CatalogFailure.class)
                    .extracting(Throwable::getMessage).isEqualTo("Catalog request validation failed");
        }
    }

    @Test
    void acceptsPositiveWholeVndWithinTheDatabaseAndJsonBound() {
        assertThat(CatalogRules.price(new BigDecimal("12500000"))).isEqualByComparingTo("12500000");
        assertThat(CatalogRules.price(new BigDecimal("999999999999999"))).isEqualByComparingTo("999999999999999");
        for (BigDecimal value : new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ONE.negate(),
                new BigDecimal("1.01"), new BigDecimal("1000000000000000")}) {
            assertThatThrownBy(() -> CatalogRules.price(value)).isInstanceOf(CatalogFailure.class);
        }
    }

    @Test
    void requiresBilingualPublishContentAndRejectsDuplicateLocales() {
        var vi = new ProductTranslation("vi", "Vòng ngọc", "Mô tả", "", "");
        var en = new ProductTranslation("en", "Jade bangle", "Description", "", "");
        CatalogRules.requirePublishable(List.of(vi, en));
        assertThatThrownBy(() -> CatalogRules.requirePublishable(List.of(vi))).isInstanceOf(CatalogFailure.class);
        assertThatThrownBy(() -> CatalogRules.translations(List.of("vi", "vi"), false))
                .isInstanceOf(CatalogFailure.class);
        assertThatThrownBy(() -> CatalogRules.translations(List.of("vi", "fr"), true))
                .isInstanceOf(CatalogFailure.class);
    }

    @Test
    void validatesLocaleAndAssociationBounds() {
        assertThat(CatalogRules.locale("vi")).isEqualTo("vi");
        assertThat(CatalogRules.locale("en")).isEqualTo("en");
        assertThatThrownBy(() -> CatalogRules.locale("fr")).isInstanceOfSatisfying(CatalogFailure.class,
                failure -> assertThat(failure.code()).isEqualTo("UNSUPPORTED_LOCALE"));
        assertThat(CatalogRules.references(List.of(), "categoryIds")).isEmpty();
        assertThatThrownBy(() -> CatalogRules.references(java.util.stream.IntStream.range(0, 51)
                .mapToObj(index -> java.util.UUID.randomUUID()).toList(), "categoryIds"))
                .isInstanceOf(CatalogFailure.class);
    }
}
