package com.ldyn.catalog.web;

import com.ldyn.catalog.application.CatalogService;
import com.ldyn.gemology.application.GemologyService;
import com.ldyn.media.application.MediaService;
import com.ldyn.certificate.application.CertificateService;
import com.ldyn.catalog.domain.CatalogPage;
import com.ldyn.catalog.domain.CatalogRules;
import com.ldyn.catalog.domain.ProductDiscovery;
import com.ldyn.catalog.domain.TaxonomyKind;
import com.ldyn.catalog.web.dto.PageResponse;
import com.ldyn.catalog.web.dto.PublicProductResponse;
import com.ldyn.catalog.web.dto.PublicProductSummary;
import com.ldyn.catalog.web.dto.PublicTaxonomyResponse;
import com.ldyn.catalog.web.dto.ProductFacetsResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.util.MultiValueMap;
import java.util.UUID;

/** Anonymous, published-only catalog reads. Admin sessions use the same public boundary. */
@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final CatalogService service;
    private final GemologyService gemology;
    private final MediaService media;
    private final CertificateService certificates;

    public CatalogController(CatalogService service, GemologyService gemology, MediaService media, CertificateService certificates) {
        this.service = service; this.gemology = gemology; this.media = media; this.certificates = certificates;
    }

    @GetMapping("/products")
    public PageResponse<PublicProductSummary> products(@RequestParam MultiValueMap<String, String> parameters) {
        var discovery = ProductDiscovery.parse(parameters);
        var result = service.publicProducts(discovery);
        var ids = result.items().stream().map(item -> item.product().id()).toList();
        var primary = media.primaryMedia(ids, discovery.locale());
        return PageResponse.from(result, item -> PublicProductSummary.from(item, primary.get(item.product().id())));
    }

    @GetMapping("/products/facets")
    public ProductFacetsResponse facets(@RequestParam MultiValueMap<String, String> parameters) {
        return ProductFacetsResponse.from(service.publicFacets(ProductDiscovery.parse(parameters)));
    }

    @GetMapping("/products/{slug}")
    public PublicProductResponse product(@PathVariable String slug,
            @RequestParam(defaultValue = "vi") String locale) {
        var product = service.publicProduct(slug, CatalogRules.locale(locale));
        UUID id = product.product().product().id();
        var publicCertificates = certificates.list(id, true);
        var assets = publicCertificates.stream().collect(java.util.stream.Collectors.toMap(c -> c.id(), c -> media.publicCertificateAssets(c.id())));
        return PublicProductResponse.from(product, gemology.details(id), media.publicMedia(id, locale), publicCertificates, assets);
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
