package com.ldyn.media;

import com.ldyn.identity.application.RoleService;
import com.ldyn.identity.support.AuthPostgresSupport;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.assertj.core.api.Assertions.assertThat;

class MediaBrowserE2E extends AuthPostgresSupport {
    private static final Path ROOT;
    static { try { ROOT = Files.createTempDirectory("ldyn-media-browser"); } catch (Exception e) { throw new ExceptionInInitializerError(e); } }
    @DynamicPropertySource static void mediaRoot(DynamicPropertyRegistry registry) { registry.add("ldyn.media.adapter", () -> "local"); registry.add("ldyn.media.storage-root", ROOT::toString); }
    @Autowired org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext web;
    @Autowired RoleService roles;
    @Test @Timeout(180) void browserCanInspectThePublishedMediaGallery() throws Exception {
        for (String table : new String[]{"certificate_attachments", "product_media_translations", "product_media", "stored_objects", "product_certificates", "product_discovery_attributes", "product_discovery_profiles", "gemological_profiles", "jewelry_attributes", "product_categories", "product_collections", "product_translations", "products", "category_translations", "collection_translations", "categories", "collections"}) jdbc.update("DELETE FROM " + table);
        verifiedCustomer("catalog-admin@example.com"); UUID admin=jdbc.queryForObject("SELECT id FROM users WHERE email='catalog-admin@example.com'",UUID.class); roles.bootstrap(admin,"media-browser-bootstrap");
        Path log=Path.of("target","media-browser.log"); Process process=new ProcessBuilder(System.getenv().getOrDefault("LDYN_NODE_BIN","node"),Path.of("..","e2e","media-browser-smoke.mjs").toAbsolutePath().toString(),"http://localhost:"+web.getWebServer().getPort()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try { assertThat(process.waitFor(160, TimeUnit.SECONDS)).isTrue(); assertThat(process.exitValue()).as("Browser output: %s", Files.readString(log)).isZero(); assertThat(Files.readString(log)).contains("PASS: media browser desktop","PASS: media browser mobile"); } finally { process.destroyForcibly(); }
    }
}
