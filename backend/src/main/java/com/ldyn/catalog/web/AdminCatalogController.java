package com.ldyn.catalog.web;

import com.ldyn.catalog.application.CatalogService;
import com.ldyn.catalog.domain.CatalogPage;
import com.ldyn.catalog.domain.ProductInput;
import com.ldyn.catalog.domain.TaxonomyKind;
import com.ldyn.catalog.web.dto.AdminProductResponse;
import com.ldyn.catalog.web.dto.AdminTaxonomyResponse;
import com.ldyn.catalog.web.dto.PageResponse;
import com.ldyn.catalog.web.dto.ProductRequest;
import com.ldyn.catalog.web.dto.TaxonomyRequest;
import com.ldyn.common.web.RequestIdFilter;
import com.ldyn.identity.domain.CustomerPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminCatalogController {
    private final CatalogService service;

    public AdminCatalogController(CatalogService service) { this.service = service; }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminProductResponse createProduct(@RequestBody ProductRequest request, @AuthenticationPrincipal CustomerPrincipal actor, HttpServletRequest http) {
        return AdminProductResponse.from(service.createProduct(toProduct(request), actor.userId(), RequestIdFilter.getRequestId(http)));
    }

    @GetMapping("/products")
    public PageResponse<AdminProductResponse> products(
            @RequestParam(defaultValue = "0") String page,
            @RequestParam(defaultValue = "20") String size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        return PageResponse.from(service.adminProducts(CatalogPage.parse(page, size, sort, true)), AdminProductResponse::from);
    }

    @GetMapping("/products/{id}")
    public AdminProductResponse product(@PathVariable UUID id) {
        return AdminProductResponse.from(service.adminProduct(id));
    }

    @PutMapping("/products/{id}")
    public AdminProductResponse updateProduct(@PathVariable UUID id, @RequestBody ProductRequest request, @AuthenticationPrincipal CustomerPrincipal actor, HttpServletRequest http) {
        return AdminProductResponse.from(service.updateProduct(id, toProduct(request), actor.userId(), RequestIdFilter.getRequestId(http)));
    }

    @PostMapping("/products/{id}/publish")
    public AdminProductResponse publish(@PathVariable UUID id, @AuthenticationPrincipal CustomerPrincipal actor, HttpServletRequest http) {
        return AdminProductResponse.from(service.publish(id, actor.userId(), RequestIdFilter.getRequestId(http)));
    }

    @PostMapping("/products/{id}/archive")
    public AdminProductResponse archive(@PathVariable UUID id, @AuthenticationPrincipal CustomerPrincipal actor, HttpServletRequest http) {
        return AdminProductResponse.from(service.archive(id, actor.userId(), RequestIdFilter.getRequestId(http)));
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminTaxonomyResponse createCategory(@RequestBody TaxonomyRequest request) {
        return AdminTaxonomyResponse.from(service.createTaxonomy(TaxonomyKind.CATEGORY, request.toInput()));
    }

    @PutMapping("/categories/{id}")
    public AdminTaxonomyResponse updateCategory(@PathVariable UUID id, @RequestBody TaxonomyRequest request) {
        return AdminTaxonomyResponse.from(service.updateTaxonomy(TaxonomyKind.CATEGORY, id, request.toInput()));
    }

    @PostMapping("/collections")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminTaxonomyResponse createCollection(@RequestBody TaxonomyRequest request) {
        return AdminTaxonomyResponse.from(service.createTaxonomy(TaxonomyKind.COLLECTION, request.toInput()));
    }

    @PutMapping("/collections/{id}")
    public AdminTaxonomyResponse updateCollection(@PathVariable UUID id, @RequestBody TaxonomyRequest request) {
        return AdminTaxonomyResponse.from(service.updateTaxonomy(TaxonomyKind.COLLECTION, id, request.toInput()));
    }

    private static ProductInput toProduct(ProductRequest request) {
        if (request == null) throw com.ldyn.catalog.domain.CatalogFailure.validation("request");
        return request.toInput();
    }
}
