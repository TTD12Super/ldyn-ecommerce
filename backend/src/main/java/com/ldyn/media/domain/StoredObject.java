package com.ldyn.media.domain;

import com.ldyn.media.domain.MediaRules.Purpose;
import java.time.Instant;
import java.util.UUID;

/** Internal persistence model. Never serialize objectKey or creator in customer DTOs. */
public record StoredObject(UUID id, UUID productId, UUID certificateId, UUID zoomMediaId, String objectKey,
        Purpose purpose, String state, String declaredType, long declaredSize, String expectedChecksum,
        String contentType, Long sizeBytes, String checksum, Integer width, Integer height,
        UUID createdBy, Instant expiresAt) { }
