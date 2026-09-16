package com.ldyn.catalog.web;

import com.ldyn.catalog.application.CatalogService;
import com.ldyn.gemology.application.GemologyService;
import com.ldyn.catalog.domain.CatalogPage;
import com.ldyn.catalog.domain.CatalogRules;
import com.ldyn.catalog.domain.TaxonomyKind;
import com.ldyn.catalog.web.dto.PageResponse;
import com.ldyn.catalog.web.dto.PublicProductResponse;
import com.ldyn.catalog.web.dto.PublicProductSummary;
import com.ldyn.catalog.web.dto.PublicTaxonomyResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Anonymous, published-only catalog reads. Admin sessions use the same public boundary. */
@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final CatalogService service;
    private final GemologyService gemology;

    public CatalogController(CatalogService service, GemologyService gemology) {
        this.service = service; this.gemology = gemology;
    }

    @GetMapping("/products")
    public PageResponse<PublicProductSummary> products(
            @RequestParam(defaultValue = "0") String page,
            @RequestParam(defaultValue = "20") String size,
            @RequestParam(defaultValue = "createdAt,desc") String sort,
            @RequestParam(defaultValue = "vi") String locale) {
        return PageResponse.from(service.publicProducts(CatalogPage.parse(page, size, sort, true), CatalogRules.locale(locale)),
                PublicProductSummary::from);
    }

    @GetMapping("/products/{slug}")
    public PublicProductResponse product(@PathVariable String slug,
            @RequestParam(defaultValue = "vi") String locale) {
        var product = service.publicProduct(slug, CatalogRules.locale(locale));
        return PublicProductResponse.from(product, gemology.details(product.product().product().id()));
    }

    @GetMapping("/categories")
    public PageResponse<PublicTaxonomyResponse> categories(
            @RequestParam(defaultValue = "0") String page,
            @RequestParam(defaultValue = "20") String size,
            @RequestParam(defaultValue = "createdAt,desc") String sort,
            @RequestParam(defaultValue = "vi") String locale) {
        return PageResponse.from(service.publicTaxonomies(TaxonomyKind.CATEGORY,
                CatalogPage.parse(page, size, sort, false), CatalogRules.locale(locale)), PublicTaxonomyResponse::from);
    }

    @GetMapping("/categories/{slug}")
    public PublicTaxonomyResponse category(@PathVariable String slug,
            @RequestParam(defaultValue = "vi") String locale) {
        return PublicTaxonomyResponse.from(service.publicTaxonomy(TaxonomyKind.CATEGORY, slug, CatalogRules.locale(locale)));
    }

    @GetMapping("/collections")
    public PageResponse<PublicTaxonomyResponse> collections(
            @RequestParam(defaultValue = "0") String page,
            @RequestParam(defaultValue = "20") String size,
            @RequestParam(defaultValue = "createdAt,desc") String sort,
            @RequestParam(defaultValue = "vi") String locale) {
        return PageResponse.from(service.publicTaxonomies(TaxonomyKind.COLLECTION,
                CatalogPage.parse(page, size, sort, false), CatalogRules.locale(locale)), PublicTaxonomyResponse::from);
    }

    @GetMapping("/collections/{slug}")
    public PublicTaxonomyResponse collection(@PathVariable String slug,
            @RequestParam(defaultValue = "vi") String locale) {
        return PublicTaxonomyResponse.from(service.publicTaxonomy(TaxonomyKind.COLLECTION, slug, CatalogRules.locale(locale)));
    }
}
