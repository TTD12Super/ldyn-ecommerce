package com.ldyn.catalog.web.dto;

import com.ldyn.catalog.infrastructure.CatalogRepository.FacetRow;
import java.util.List;
import java.util.Map;

/** Legacy facets are catalog-derived; controlled discovery facets include the registry with scoped counts. */
public record ProductFacetsResponse(
        List<FacetOption> jewelryTypes,
        List<FacetOption> species,
        List<FacetOption> primaryColors,
        List<FacetOption> transparencies,
        List<FacetOption> treatments,
        List<FacetOption> jadeClassifications,
        List<FacetOption> origins,
        List<FacetOption> laboratories,
        List<FacetOption> collections,
        List<FacetOption> categories,
        List<FacetOption> availability,
        List<FacetOption> hasCertificate,
        List<FacetOption> gemstones,
        List<FacetOption> grades,
        List<FacetOption> colors,
        List<FacetOption> stoneOrigins,
        List<FacetOption> stoneTreatments,
        List<FacetOption> productTypes) {

    public record FacetOption(String value, String label, long count) { }

    public static ProductFacetsResponse from(Map<String, List<FacetRow>> facets) {
        return new ProductFacetsResponse(values(facets, "jewelryTypes"), values(facets, "species"),
                values(facets, "primaryColors"), values(facets, "transparencies"), values(facets, "treatments"),
                values(facets, "jadeClassifications"), values(facets, "origins"), values(facets, "laboratories"),
                values(facets, "collections"), values(facets, "categories"), values(facets, "availability"),
                values(facets, "hasCertificate"), values(facets, "gemstones"), values(facets, "grades"),
                values(facets, "colors"), values(facets, "stoneOrigins"), values(facets, "stoneTreatments"), values(facets, "productTypes"));
    }

    private static List<FacetOption> values(Map<String, List<FacetRow>> facets, String key) {
        return facets.getOrDefault(key, List.of()).stream()
                .map(value -> new FacetOption(value.value(), value.label(), value.count())).toList();
    }
}
