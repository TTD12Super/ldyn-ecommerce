package com.ldyn.media.domain;

import com.ldyn.certificate.domain.CertificateInput;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MediaViews {
    private MediaViews() { }
    public record Asset(UUID id, String url, String contentType, long sizeBytes, Integer width, Integer height) { }
    public record Media(UUID id, String kind, int sortOrder, boolean primary, String altText,
            Map<String, String> translations, Asset display, Asset zoom) { }
    public record Attachment(UUID id, int sortOrder, boolean publiclyVisible, Asset asset) { }
    public record Certificate(UUID id, CertificateInput metadata, String evidence, List<Attachment> attachments) { }
    public record Detail(List<Media> media, List<Certificate> certificates) { }
}
