package com.ldyn.media.application;

import java.io.InputStream;
import java.util.UUID;

/** Private object-store port. A future S3 adapter must preserve immutable writes and inspected-byte identity. */
public interface ObjectStorage {
    record UploadTarget(String method, String url) { }
    record Inspection(String contentType, long size, String sha256, Integer width, Integer height, Long durationMs) { }
    UploadTarget target(UUID uploadId);
    void put(String key, InputStream source, long expectedSize);
    Inspection inspect(String key, String declaredType, long expectedSize);
    InputStream open(String key);
    void delete(String key);
}
