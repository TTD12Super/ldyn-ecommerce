package com.ldyn.common;

import static org.assertj.core.api.Assertions.assertThat;
import com.ldyn.identity.support.AuthPostgresSupport;
import com.ldyn.identity.support.MockBrowser;
import org.junit.jupiter.api.Test;

class HealthContractIT extends AuthPostgresSupport {
    @Test void readinessReportsDatabaseAvailability() throws Exception {
        var response = new MockBrowser(mvc, mapper).getPath("/api/v1/ready");
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(mapper.readTree(response.getContentAsString()).get("database").asText()).isEqualTo("UP");
    }
}
