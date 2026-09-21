package com.ldyn.catalog;

import com.ldyn.identity.application.RoleService;
import com.ldyn.identity.support.AuthPostgresSupport;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import static org.assertj.core.api.Assertions.assertThat;

/** Built storefront, real HTTP/security/session cookies and isolated PostgreSQL. */
class CatalogBrowserE2E extends AuthPostgresSupport {
    @LocalServerPort int port;
    @Autowired RoleService roles;

    @Test @Timeout(150)
    void adminPublishesBilingualCatalogAndGuestBrowsesThenLosesArchivedProduct() throws Exception {
        for (String table : new String[]{"product_discovery_attributes", "product_discovery_profiles", "gemological_profiles", "jewelry_attributes", "product_categories", "product_collections", "product_translations",
                "products", "category_translations", "collection_translations", "categories", "collections"}) {
            jdbc.update("DELETE FROM " + table);
        }
        verifiedCustomer("catalog-admin@example.com");
        UUID admin = jdbc.queryForObject("SELECT id FROM users WHERE email='catalog-admin@example.com'", UUID.class);
        roles.bootstrap(admin, "catalog-browser-bootstrap");
        Path log = Path.of("target", "catalog-browser.log");
        Process process = new ProcessBuilder(System.getenv().getOrDefault("LDYN_NODE_BIN", "node"),
                Path.of("..", "e2e", "catalog-browser-smoke.mjs").toAbsolutePath().toString(),
                "http://localhost:" + port).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertThat(process.waitFor(130, TimeUnit.SECONDS)).as("Catalog browser timeout").isTrue();
            assertThat(process.exitValue()).as("Browser output: %s", Files.readString(log)).isZero();
            assertThat(Files.readString(log)).contains("PASS: catalog desktop", "PASS: catalog mobile");
        } finally { process.destroyForcibly(); }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM products WHERE status='ARCHIVED'", Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM product_translations", Integer.class)).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM product_categories", Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM product_collections", Integer.class)).isEqualTo(2);
    }
}
