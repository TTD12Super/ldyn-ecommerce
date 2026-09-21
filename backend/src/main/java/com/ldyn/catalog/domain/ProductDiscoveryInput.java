package com.ldyn.catalog.domain;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Controlled customer taxonomy attached to a product; legacy gemology remains separate. */
public record ProductDiscoveryInput(String gemstoneType, String productType, Set<String> grades, Set<String> colors,
        Set<String> origins, Set<String> treatments) {
    public ProductDiscoveryInput {
        gemstoneType = gemstoneType == null ? null : GemstoneType.parse(gemstoneType).name();
        productType = productType == null ? null : ProductType.parse(productType).name();
        grades = copy(grades, "stoneGrade"); colors = copy(colors, "stoneColor"); origins = copy(origins, "stoneOrigin"); treatments = copy(treatments, "stoneTreatment");
        GemstoneFacetRegistry.validate(gemstoneType == null ? Set.of() : Set.of(gemstoneType), grades, colors, origins, treatments);
    }
    public static ProductDiscoveryInput of(String gemstoneType, String productType, Set<String> grades, Set<String> colors, Set<String> origins, Set<String> treatments) {
        return new ProductDiscoveryInput(gemstoneType, productType, grades, colors, origins, treatments);
    }
    private static Set<String> copy(Set<String> values, String field) {
        if (values == null) return Set.of();
        if (values.size() > 10 || values.stream().anyMatch(value -> value == null || value.isBlank())) throw CatalogFailure.validation(field);
        return Set.copyOf(new LinkedHashSet<>(values));
    }
}
