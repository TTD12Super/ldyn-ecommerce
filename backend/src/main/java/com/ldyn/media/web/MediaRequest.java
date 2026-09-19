package com.ldyn.media.web;

import com.ldyn.media.domain.MediaRules.Purpose;
import java.util.Map;
import java.util.UUID;

public final class MediaRequest {
    private MediaRequest() { }
    public record Authorize(Purpose purpose, String contentType, long size, String filename, String checksumSha256, UUID certificateId) { }
    public record Finalize(String kind, int sortOrder, boolean primary, Map<String,String> altText, UUID zoomUploadId) { }
    public record AttachmentFinalize(int sortOrder, boolean publiclyVisible) { }
}
