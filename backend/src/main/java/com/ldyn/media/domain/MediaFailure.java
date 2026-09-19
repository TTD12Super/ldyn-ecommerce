package com.ldyn.media.domain;

public class MediaFailure extends RuntimeException {
    private final int status;
    private final String code;
    public MediaFailure(int status, String code, String message) { super(message); this.status = status; this.code = code; }
    public int status() { return status; }
    public String code() { return code; }
    public static MediaFailure invalid() { return new MediaFailure(400, "INVALID_MEDIA", "Invalid media or certificate input"); }
    public static MediaFailure missing() { return new MediaFailure(404, "ASSET_NOT_FOUND", "Asset is not available"); }
    public static MediaFailure conflict() { return new MediaFailure(409, "UPLOAD_CONFLICT", "Upload state conflicts with this operation"); }
    public static MediaFailure unavailable() { return new MediaFailure(503, "STORAGE_UNAVAILABLE", "Media storage is unavailable"); }
    public static MediaFailure tooLarge() { return new MediaFailure(413, "MEDIA_LIMIT_EXCEEDED", "Media exceeds the allowed limit"); }
}
