package com.ldyn.media;

import com.ldyn.media.domain.MediaFailure;
import com.ldyn.media.domain.MediaRules;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class MediaRulesTest {
    @Test void acceptsOnlyPurposeMatchedSafeNamesAndTypes() {
        assertThatCode(() -> MediaRules.Purpose.PRODUCT_IMAGE.validate("image/png", "ring.png")).doesNotThrowAnyException();
        assertThatCode(() -> MediaRules.Purpose.CERTIFICATE_PDF.validate("application/pdf", "report.pdf")).doesNotThrowAnyException();
        assertThatThrownBy(() -> MediaRules.Purpose.PRODUCT_IMAGE.validate("image/svg+xml", "ring.svg")).isInstanceOf(MediaFailure.class);
        assertThatThrownBy(() -> MediaRules.Purpose.PRODUCT_IMAGE.validate("image/png", "../ring.png")).isInstanceOf(MediaFailure.class);
        assertThatThrownBy(() -> MediaRules.Purpose.PRODUCT_VIDEO.validate("video/mp4", "movie.html")).isInstanceOf(MediaFailure.class);
    }
}
