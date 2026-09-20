package com.ldyn.catalog.domain;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductDiscoveryTest {
    @Test void normalizesBoundedSearchAndRepeatedValues() {
        var search = ProductDiscovery.parse(Map.of(
                "q", List.of("  Vòng   NGỌC "),
                "primaryColor", List.of(" Green ", "green", "lavender"),
                "jewelryType", List.of("BANGLE"),
                "minPriceVnd", List.of("10000000"),
                "maxPriceVnd", List.of("30000000"),
                "sort", List.of("sellingPriceVnd,asc"),
                "availability", List.of("AVAILABLE")));
        assertThat(search.availability()).isEqualTo("AVAILABLE");
        assertThat(search.query()).isEqualTo("Vòng NGỌC");
        assertThat(search.primaryColors()).containsExactlyInAnyOrder("green", "lavender");
        assertThat(search.jewelryTypes()).containsExactly("BANGLE");
        assertThat(search.page().orderBy()).isEqualTo("p.selling_price_vnd ASC, p.id ASC");
    }

    @Test void treatsBlankQueryAsNoSearch() {
        assertThat(ProductDiscovery.parse(Map.of("q", List.of(" \t "))).query()).isNull();
    }

    @Test void rejectsEveryUnboundedMalformedOrAmbiguousInput() {
        for (var input : List.of(
                Map.of("unknown", List.of("value")),
                Map.of("availability", List.of("maybe")),
                Map.of("availability", List.of("AVAILABLE", "UNAVAILABLE")),
                Map.of("q", List.of("x".repeat(121))),
                Map.of("q", List.of("bad\u0000query")),
                Map.of("jewelryType", List.of("WATCH")),
                Map.of("transparency", List.of("translucent")),
                Map.of("minPriceVnd", List.of("1.5")),
                Map.of("innerDiameterMinMm", List.of("0")),
                Map.of("innerDiameterMinMm", List.of("58"), "innerDiameterMaxMm", List.of("56")),
                Map.of("hasCertificate", List.of("yes")),
                Map.of("sort", List.of("createdAt,desc", "createdAt,asc")),
                Map.of("species", List.of("a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k")))) {
            assertThatThrownBy(() -> ProductDiscovery.parse(input)).isInstanceOf(CatalogFailure.class);
        }
    }
}
