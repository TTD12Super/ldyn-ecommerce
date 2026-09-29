package com.ldyn.identity;

import static org.assertj.core.api.Assertions.assertThat;
import com.ldyn.identity.support.AuthPostgresSupport;
import com.ldyn.identity.support.MockBrowser;
import org.junit.jupiter.api.Test;

class SecurityHeadersIT extends AuthPostgresSupport {
    @Test void publicResponsesIncludeBaselineSecurityHeaders() throws Exception {
        var response = new MockBrowser(mvc, mapper).getPath("/api/v1/health");
        assertThat(response.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(response.getHeader("X-Frame-Options")).isEqualTo("DENY");
        assertThat(response.getHeader("Referrer-Policy")).isEqualTo("strict-origin-when-cross-origin");
        assertThat(response.getHeader("Permissions-Policy")).contains("camera=()");
    }
}
