package com.ldyn.media.infrastructure;

import com.ldyn.media.domain.MediaRules.Purpose;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("ldyn.media")
public record MediaProperties(@DefaultValue("disabled") String adapter, String storageRoot,
        @DefaultValue("15728640") long imageBytes, @DefaultValue("31457280") long zoomBytes,
        @DefaultValue("26214400") long pdfBytes, @DefaultValue("104857600") long videoBytes,
        @DefaultValue("20") int maxMedia, @DefaultValue("10") int maxCertificates,
        @DefaultValue("10") int maxAttachments, @DefaultValue("240") int maxAltLength,
        @DefaultValue("8192") int maxSnapshotBytes, @DefaultValue("15m") Duration uploadTtl) {
    public MediaProperties {
        if (!java.util.Set.of("disabled", "local").contains(adapter)
                || imageBytes < 1 || imageBytes > 15728640 || zoomBytes < 1 || zoomBytes > 31457280
                || pdfBytes < 1 || pdfBytes > 26214400 || videoBytes < 1 || videoBytes > 104857600
                || maxMedia < 1 || maxMedia > 100 || maxCertificates < 1 || maxCertificates > 20
                || maxAttachments < 1 || maxAttachments > 20 || maxAltLength < 1 || maxAltLength > 240
                || maxSnapshotBytes < 2 || maxSnapshotBytes > 8192 || uploadTtl == null || uploadTtl.isNegative()
                || uploadTtl.isZero() || uploadTtl.compareTo(Duration.ofHours(1)) > 0) throw new IllegalArgumentException("Invalid media configuration");
    }
    public long limit(Purpose purpose) {
        return switch (purpose) {
            case PRODUCT_IMAGE, CERTIFICATE_IMAGE -> imageBytes;
            case PRODUCT_ZOOM -> zoomBytes;
            case PRODUCT_VIDEO -> videoBytes;
            case CERTIFICATE_PDF -> pdfBytes;
        };
    }
}
