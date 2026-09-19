package com.ldyn.media.domain;

import java.util.Map;

public final class MediaRules {
    private MediaRules() { }
    public static String text(String value, int max, boolean required) {
        if (value == null) { if (required) throw MediaFailure.invalid(); return null; }
        String result = value.trim();
        if (result.length() > max || (required && result.isBlank())
                || value.codePoints().anyMatch(Character::isISOControl) || result.contains("<") || result.contains(">")) throw MediaFailure.invalid();
        return result;
    }
    public static Map<String, String> alt(Map<String, String> values, int max) {
        if (values == null || values.size() > 2 || !values.keySet().stream().allMatch(k -> k.equals("vi") || k.equals("en"))) throw MediaFailure.invalid();
        var result = new java.util.HashMap<String, String>();
        values.forEach((key, value) -> result.put(key, text(value, max, true)));
        return Map.copyOf(result);
    }
    public enum Purpose {
        PRODUCT_IMAGE, PRODUCT_ZOOM, PRODUCT_VIDEO, CERTIFICATE_IMAGE, CERTIFICATE_PDF;
        public boolean certificate() { return this == CERTIFICATE_IMAGE || this == CERTIFICATE_PDF; }
        public boolean image() { return this == PRODUCT_IMAGE || this == PRODUCT_ZOOM || this == CERTIFICATE_IMAGE; }
        public void validate(String mime, String filename) {
            if (mime == null || filename == null || !filename.matches("[A-Za-z0-9][A-Za-z0-9_.-]{0,119}") || filename.contains("..")) throw MediaFailure.invalid();
            String lower = filename.toLowerCase(java.util.Locale.ROOT);
            boolean valid = image() ? ((mime.equals("image/png") && lower.endsWith(".png")) || (mime.equals("image/jpeg") && (lower.endsWith(".jpg") || lower.endsWith(".jpeg"))))
                    : this == PRODUCT_VIDEO ? mime.equals("video/mp4") && lower.endsWith(".mp4")
                    : mime.equals("application/pdf") && lower.endsWith(".pdf");
            if (!valid) throw MediaFailure.invalid();
        }
    }
}
