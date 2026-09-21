package com.ldyn.catalog.domain;

import java.util.Map;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GemstoneDiscoveryTest {
    @Test void acceptsStoneSpecificValuesAndPreservesAndOrSets() {
        var discovery = ProductDiscovery.parse(Map.of(
                "gemstoneType", List.of("JADEITE"), "stoneGrade", List.of("NEP_BANG", "BANG"),
                "stoneColor", List.of("YANG_GREEN", "LAVENDER"), "stoneTreatment", List.of("A"), "productType", List.of("BANGLE")));
        assertThat(discovery.gemstoneTypes()).containsExactly("JADEITE");
        assertThat(discovery.stoneGrades()).containsExactlyInAnyOrder("NEP_BANG", "BANG");
        assertThat(discovery.productTypes()).containsExactly("BANGLE");
    }

    @Test void rejectsUnknownAndCrossStoneValues() {
        assertThatThrownBy(() -> ProductDiscovery.parse(Map.of("gemstoneType", List.of("RUBY"), "stoneGrade", List.of("NEP_BANG"))))
                .isInstanceOf(CatalogFailure.class);
        assertThatThrownBy(() -> ProductDiscovery.parse(Map.of("gemstoneType", List.of("RUBY"), "stoneTreatment", List.of("A"))))
                .isInstanceOf(CatalogFailure.class);
        assertThatThrownBy(() -> ProductDiscovery.parse(Map.of("productType", List.of("WATCH"))))
                .isInstanceOf(CatalogFailure.class);
    }

    @Test void registryUsesLocalizedLabelsWithoutPretendingTradeGradesAreLabStandards() {
        assertThat(GemstoneFacetRegistry.label(GemstoneFacetKey.GRADE, "NEP_BANG", "vi")).isEqualTo("Nếp băng");
        assertThat(GemstoneFacetRegistry.label(GemstoneFacetKey.GRADE, "NEP_BANG", "en")).isEqualTo("Icy Glutinous");
        assertThat(ProductType.RING.label("vi")).isEqualTo("Nhẫn");
    }
}
