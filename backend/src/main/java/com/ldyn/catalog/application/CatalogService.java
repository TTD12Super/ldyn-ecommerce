package com.ldyn.catalog.application;

import com.ldyn.catalog.domain.*;
import com.ldyn.catalog.infrastructure.CatalogRepository;
import com.ldyn.catalog.infrastructure.CatalogRepository.*;
import com.ldyn.audit.infrastructure.AdminAuditRepository;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {
    public record AdminProduct(ProductRow product, ProductContent content) { }
    public record PublicProduct(LocalizedProduct product, List<LocalizedTaxonomy> categories, List<LocalizedTaxonomy> collections) { }
    public record AdminTaxonomy(TaxonomyRow taxonomy, List<TaxonomyTranslation> translations) { }
    private final CatalogRepository repository;
    private final AdminAuditRepository audit;
    private final Clock clock;
    public CatalogService(CatalogRepository repository, AdminAuditRepository audit, Clock clock) {
        this.repository = repository; this.audit = audit; this.clock = clock;
    }

    /** Product-owned modules join this lock so edits and publication are serialized. */
    @Transactional
    public void requireEditableProduct(UUID id) {
        requiredProduct(id, true).status().requireEditable();
    }

    @Transactional(readOnly = true)
    public void requireProduct(UUID id) { requiredProduct(id, false); }

    @Transactional
    public AdminProduct createProduct(ProductInput input) {
        return createProduct(input, null, null);
    }
    @Transactional
    public AdminProduct createProduct(ProductInput input, UUID actor, String requestId) {
        requireReferences(input);
        return write(() -> {
            var result = adminProduct(repository.createProduct(input, clock.instant()));
            recordAudit(actor, "PRODUCT_CREATED", "PRODUCT", result.product().id(), requestId);
            return result;
        });
    }
    @Transactional
    public AdminProduct updateProduct(UUID id, ProductInput input) {
        return updateProduct(id, input, null, null);
    }
    @Transactional
    public AdminProduct updateProduct(UUID id, ProductInput input, UUID actor, String requestId) {
        ProductRow current = requiredProduct(id, true);
        current.status().requireEditable();
        immutableSlug(current.slug(), input.slug());
        requireReferences(input);
        return write(() -> {
            repository.updateProduct(id, input, clock.instant());
            var result = adminProduct(id);
            recordAudit(actor, "PRODUCT_UPDATED", "PRODUCT", id, requestId);
            return result;
        });
    }
    @Transactional
    public AdminProduct publish(UUID id) {
        return publish(id, null, null);
    }
    @Transactional
    public AdminProduct publish(UUID id, UUID actor, String requestId) {
        ProductRow current = requiredProduct(id, true);
        ProductStatus next = current.status().publish();
        CatalogRules.requirePublishable(repository.productContent(List.of(id)).get(id).translations());
        repository.changeStatus(id, next, clock.instant());
        var result = adminProduct(id);
        recordAudit(actor, "PRODUCT_PUBLISHED", "PRODUCT", id, requestId);
        return result;
    }
    @Transactional
    public AdminProduct archive(UUID id) {
        return archive(id, null, null);
    }
    @Transactional
    public AdminProduct archive(UUID id, UUID actor, String requestId) {
        ProductRow current = requiredProduct(id, true);
        repository.changeStatus(id, current.status().archive(), clock.instant());
        var result = adminProduct(id);
        recordAudit(actor, "PRODUCT_ARCHIVED", "PRODUCT", id, requestId);
        return result;
    }
    @Transactional(readOnly = true)
    public AdminProduct adminProduct(UUID id) {
        ProductRow product = requiredProduct(id, false);
        return new AdminProduct(product, repository.productContent(List.of(id)).get(id));
    }
    @Transactional(readOnly = true)
    public CatalogResult<AdminProduct> adminProducts(CatalogPage page) {
        List<ProductRow> products = repository.adminProducts(page);
        var contents = repository.productContent(products.stream().map(ProductRow::id).toList());
        return new CatalogResult<>(products.stream().map(product -> new AdminProduct(product, contents.get(product.id()))).toList(),
                repository.productCount(false), page);
    }
    @Transactional(readOnly = true)
    public CatalogResult<LocalizedProduct> publicProducts(CatalogPage page, String locale) {
        CatalogRules.locale(locale);
        return new CatalogResult<>(repository.publicProducts(page, locale), repository.productCount(true), page);
    }
    @Transactional(readOnly = true)
    public CatalogResult<LocalizedProduct> publicProducts(ProductDiscovery discovery) {
        return new CatalogResult<>(repository.publicProducts(discovery), repository.productCount(discovery), discovery.page());
    }
    @Transactional(readOnly = true)
    public java.util.Map<String, java.util.List<CatalogRepository.FacetRow>> publicFacets(String locale) {
        CatalogRules.locale(locale);
        return repository.publicFacets(locale);
    }
    @Transactional(readOnly = true)
    public java.util.Map<String, java.util.List<CatalogRepository.FacetRow>> publicFacets(ProductDiscovery discovery) {
        return repository.publicFacets(discovery.locale(), discovery);
    }
    @Transactional(readOnly = true)
    public PublicProduct publicProduct(String slug, String locale) {
        CatalogRules.locale(locale);
        var product = repository.publicProduct(slug, locale).orElseThrow(() -> CatalogFailure.missing("PRODUCT"));
        return new PublicProduct(product,
                repository.productTaxonomies(TaxonomyKind.CATEGORY, product.product().id(), locale),
                repository.productTaxonomies(TaxonomyKind.COLLECTION, product.product().id(), locale));
    }
    @Transactional
    public AdminTaxonomy createTaxonomy(TaxonomyKind kind, TaxonomyInput input) {
        return write(() -> adminTaxonomy(kind, repository.createTaxonomy(kind, input, clock.instant())));
    }
    @Transactional
    public AdminTaxonomy updateTaxonomy(TaxonomyKind kind, UUID id, TaxonomyInput input) {
        var current = repository.taxonomy(kind, id, true).orElseThrow(() -> CatalogFailure.missing(kind.name()));
        immutableSlug(current.slug(), input.slug());
        return write(() -> {
            repository.updateTaxonomy(kind, id, input, clock.instant());
            return adminTaxonomy(kind, id);
        });
    }
    @Transactional(readOnly = true)
    public CatalogResult<LocalizedTaxonomy> publicTaxonomies(TaxonomyKind kind, CatalogPage page, String locale) {
        CatalogRules.locale(locale);
        return new CatalogResult<>(repository.publicTaxonomies(kind, page, locale), repository.taxonomyCount(kind), page);
    }
    @Transactional(readOnly = true)
    public LocalizedTaxonomy publicTaxonomy(TaxonomyKind kind, String slug, String locale) {
        CatalogRules.locale(locale);
        return repository.publicTaxonomy(kind, slug, locale).orElseThrow(() -> CatalogFailure.missing(kind.name()));
    }
    private AdminTaxonomy adminTaxonomy(TaxonomyKind kind, UUID id) {
        var row = repository.taxonomy(kind, id, false).orElseThrow(() -> CatalogFailure.missing(kind.name()));
        return new AdminTaxonomy(row, repository.taxonomyTranslations(kind, id));
    }
    private ProductRow requiredProduct(UUID id, boolean lock) {
        return repository.product(id, lock).orElseThrow(() -> CatalogFailure.missing("PRODUCT"));
    }
    private void requireReferences(ProductInput input) {
        if (!repository.referencesExist(TaxonomyKind.CATEGORY, input.categoryIds())) throw CatalogFailure.missing("CATEGORY");
        if (!repository.referencesExist(TaxonomyKind.COLLECTION, input.collectionIds())) throw CatalogFailure.missing("COLLECTION");
    }
    private static void immutableSlug(String existing, String requested) {
        if (!existing.equals(requested)) throw CatalogFailure.validation("slug");
    }
    private static <T> T write(Supplier<T> operation) {
        try { return operation.get(); }
        catch (DuplicateKeyException exception) {
            // Mapping database-enforced races uses only known constraint names; details never reach the client.
            String detail = exception.getMostSpecificCause().getMessage();
            String normalized = detail == null ? "" : detail.toLowerCase(Locale.ROOT);
            String code;
            if (normalized.contains("uk_products_sku")) code = "PRODUCT_SKU_CONFLICT";
            else if (normalized.contains("uk_products_slug")) code = "PRODUCT_SLUG_CONFLICT";
            else if (normalized.contains("uk_categories_slug")) code = "CATEGORY_SLUG_CONFLICT";
            else if (normalized.contains("uk_collections_slug")) code = "COLLECTION_SLUG_CONFLICT";
            else code = "CATALOG_CONFLICT";
            throw new CatalogFailure(409, code, "Catalog identity conflicts with existing data");
        }
    }

    private void recordAudit(UUID actor, String action, String type, UUID id, String requestId) {
        if (actor != null) audit.record(actor, action, type, id, "{}", requestId, clock.instant());
    }
}
