package com.ldyn.gemology;

import com.ldyn.catalog.support.CatalogPostgresSupport;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.web.server.LocalServerPort;
import static org.assertj.core.api.Assertions.assertThat;

class GemologyBrowserE2E extends CatalogPostgresSupport {
    @LocalServerPort int port;
    @Test @Timeout(150) void adminSetsAttributesAndGuestReadsLocalizedRelevantMeasurements() throws Exception {
        admin(); // Only provision a verified ADMIN; browser independently authenticates.
        Path log = Path.of("target", "gemology-browser.log");
        Process process = new ProcessBuilder(System.getenv().getOrDefault("LDYN_NODE_BIN", "node"),
                Path.of("..", "e2e", "gemology-browser-smoke.mjs").toAbsolutePath().toString(),
                "http://localhost:" + port).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertThat(process.waitFor(130, TimeUnit.SECONDS)).as("Gemology browser timeout").isTrue();
            assertThat(process.exitValue()).as("Browser output: %s", Files.readString(log)).isZero();
            assertThat(Files.readString(log)).contains("PASS: gemology desktop", "PASS: gemology mobile");
        } finally { process.destroyForcibly(); }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM gemological_profiles", Integer.class)).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM jewelry_attributes", Integer.class)).isEqualTo(4);
    }
}
