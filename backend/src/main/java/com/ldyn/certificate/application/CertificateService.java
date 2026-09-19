package com.ldyn.certificate.application;

import com.ldyn.catalog.application.CatalogService;
import com.ldyn.certificate.domain.*;
import com.ldyn.certificate.infrastructure.CertificateRepository;
import com.ldyn.media.domain.MediaFailure;
import com.ldyn.media.infrastructure.MediaProperties;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CertificateService {
    private final CatalogService catalog;
    private final CertificateRepository repository;
    private final MediaProperties limits;
    private final Clock clock;
    public CertificateService(CatalogService catalog, CertificateRepository repository, MediaProperties limits, Clock clock) {
        this.catalog = catalog; this.repository = repository; this.limits = limits; this.clock = clock;
    }
    @Transactional(readOnly = true) public CertificateRecord require(UUID product, UUID id) { return repository.find(product, id).orElseThrow(MediaFailure::missing); }
    @Transactional(readOnly = true) public List<CertificateRecord> list(UUID product, boolean publicOnly) { catalog.requireProduct(product); return repository.list(product, publicOnly); }
    @Transactional public CertificateRecord create(UUID product, CertificateInput input) {
        catalog.requireEditableProduct(product); validate(input);
        if (repository.list(product, false).size() >= limits.maxCertificates()) throw MediaFailure.tooLarge();
        UUID id = UUID.randomUUID(); repository.insert(id, product, input, clock.instant()); return require(product, id);
    }
    @Transactional public CertificateRecord update(UUID product, UUID id, CertificateInput input) {
        catalog.requireEditableProduct(product); require(product, id); validate(input);
        repository.update(id, input, clock.instant()); return require(product, id);
    }
    @Transactional public void delete(UUID product, UUID id) { catalog.requireEditableProduct(product); require(product, id); repository.delete(id); }
    private void validate(CertificateInput input) {
        if (input.reportedSnapshot().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > limits.maxSnapshotBytes()) throw MediaFailure.tooLarge();
        if (input.issueDate() != null && input.issueDate().isAfter(java.time.LocalDate.now(clock))) throw MediaFailure.invalid();
    }
}
