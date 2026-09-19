package com.ldyn.certificate.domain;

import java.time.Instant;
import java.util.UUID;

public record CertificateRecord(UUID id, UUID productId, CertificateInput metadata, Instant createdAt, Instant updatedAt) { }
