package com.ldyn.gemology.application;

import com.ldyn.catalog.application.CatalogService;
import com.ldyn.gemology.domain.ProductGemology;
import com.ldyn.gemology.infrastructure.GemologyRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GemologyService {
    private final CatalogService catalog;
    private final GemologyRepository repository;
    private final Clock clock;
    public GemologyService(CatalogService catalog, GemologyRepository repository, Clock clock) {
        this.catalog = catalog; this.repository = repository; this.clock = clock;
    }
    @Transactional(readOnly = true)
    public ProductGemology adminRead(UUID productId) {
        catalog.requireProduct(productId);
        return repository.find(productId);
    }
    /** Called only after the catalog application service has checked public visibility. */
    @Transactional(readOnly = true)
    public ProductGemology details(UUID productId) { return repository.find(productId); }

    @Transactional
    public ProductGemology replace(UUID productId, ProductGemology value) {
        catalog.requireEditableProduct(productId);
        repository.replace(productId, value, clock.instant());
        return repository.find(productId);
    }
}
