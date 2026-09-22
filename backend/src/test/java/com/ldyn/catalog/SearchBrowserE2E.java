package com.ldyn.catalog;

import com.ldyn.catalog.support.CatalogPostgresSupport;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.assertj.core.api.Assertions.assertThat;

class SearchBrowserE2E extends CatalogPostgresSupport {
    private static final Path MEDIA_ROOT;
    static { try { MEDIA_ROOT = Files.createTempDirectory("ldyn-search-browser"); } catch (Exception e) { throw new ExceptionInInitializerError(e); } }
    @DynamicPropertySource static void media(DynamicPropertyRegistry registry) {
        registry.add("ldyn.media.adapter", () -> "local"); registry.add("ldyn.media.storage-root", MEDIA_ROOT::toString);
    }
    @LocalServerPort int port;

    @Test @Timeout(180) void guestSearchesFiltersSortsPaginatesAndRestoresUrlState() throws Exception {
        admin();
        UUID actor = jdbc.queryForObject("SELECT id FROM users WHERE email='catalog-admin@example.com'", UUID.class);
        UUID category = UUID.randomUUID(), collection = UUID.randomUUID();
        jdbc.update("INSERT INTO categories(id,slug) VALUES(?,'bangles')", category);
        jdbc.update("INSERT INTO collections(id,slug) VALUES(?,'premium-jade')", collection);
        UUID target = product("SEARCH-001", "green-jade-bangle", "Vòng ngọc lục bảo", "Emerald jade bangle", 20_000_000, "PUBLISHED", 0);
        jdbc.update("INSERT INTO product_categories(product_id,category_id) VALUES(?,?)", target, category);
        jdbc.update("INSERT INTO product_collections(product_id,collection_id) VALUES(?,?)", target, collection);
        jdbc.update("INSERT INTO gemological_profiles(product_id,species,primary_color,transparency,treatment,jade_treatment_classification,origin) VALUES(?,'jadeite','green','TRANSLUCENT','none','A','myanmar')", target);
        jdbc.update("INSERT INTO jewelry_attributes(product_id,jewelry_type,inner_diameter_mm) VALUES(?,'BANGLE',56)", target);
        discovery(target, "JADEITE", "BANGLE", "NEP_BANG", "YANG_GREEN", "MYANMAR", "A");
        jdbc.update("INSERT INTO product_certificates(id,product_id,laboratory,report_number,publicly_visible,created_at,updated_at) VALUES(?,?,'GIA','GIA-SEARCH',true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)", UUID.randomUUID(), target);
        image(target, actor);
        UUID lavender = product("SEARCH-002", "lavender-jade-bangle", "Vòng ngọc tím", "Lavender jade bangle", 30_000_000, "PUBLISHED", 1);
        jdbc.update("INSERT INTO gemological_profiles(product_id,species,primary_color,transparency,jade_treatment_classification) VALUES(?,'jadeite','lavender','OPAQUE','B')", lavender);
        jdbc.update("INSERT INTO jewelry_attributes(product_id,jewelry_type,inner_diameter_mm) VALUES(?,'BANGLE',58)", lavender);
        discovery(lavender, "JADEITE", "BANGLE", "BANG", "LAVENDER", "MYANMAR", "B");
        for (int index = 3; index <= 24; index++) product("SEARCH-" + index, "search-piece-" + index,
                "Trang sức ngọc " + index, "Jade jewelry " + index, 1_000_000 + index * 100_000, "PUBLISHED", index);
        product("SEARCH-DRAFT", "emerald-draft", "Vòng lục bảo nháp", "Emerald hidden draft", 20_000_000, "DRAFT", 30);
        product("SEARCH-ARCH", "emerald-archived", "Vòng lục bảo lưu trữ", "Emerald hidden archived", 20_000_000, "ARCHIVED", 31);

        Path log = Path.of("target", "search-browser.log");
        Process process = new ProcessBuilder(System.getenv().getOrDefault("LDYN_NODE_BIN", "node"),
                Path.of("..", "e2e", "search-browser-smoke.mjs").toAbsolutePath().toString(),
                "http://localhost:" + port).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertThat(process.waitFor(160, TimeUnit.SECONDS)).as("Search browser timeout").isTrue();
            assertThat(process.exitValue()).as("Browser output: %s", Files.readString(log)).isZero();
            assertThat(Files.readString(log)).contains("PASS: search desktop", "PASS: search mobile");
        } finally { process.destroyForcibly(); }
    }

    private UUID product(String sku, String slug, String vi, String en, long price, String status, int minutes) {
        UUID id = UUID.randomUUID(); Instant created = Instant.now().minusSeconds(minutes * 60L);
        jdbc.update("INSERT INTO products(id,sku,slug,status,selling_price_vnd,created_at,updated_at) VALUES(?,?,?,?,?,?,?)",
                id, sku, slug, status, price, Timestamp.from(created), Timestamp.from(created));
        jdbc.update("INSERT INTO product_translations(product_id,locale,name,description) VALUES(?, 'vi', ?, ?),(?, 'en', ?, ?)",
                id, vi, "Mô tả " + vi, id, en, "Description " + en);
        return id;
    }

    private void image(UUID product, UUID actor) throws Exception {
        var output = new ByteArrayOutputStream(); ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", output);
        byte[] content = output.toByteArray(); UUID object = UUID.randomUUID(), media = UUID.randomUUID();
        String key = object.toString().replace("-", ""); Files.write(MEDIA_ROOT.resolve(key), content);
        String checksum = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content)); Instant now = Instant.now();
        jdbc.update("INSERT INTO stored_objects(id,product_id,object_key,purpose,state,declared_type,declared_size,content_type,size_bytes,checksum_sha256,created_by,created_at,expires_at,finalized_at) VALUES(?,?,?,'PRODUCT_IMAGE','READY','image/png',?,'image/png',?,?,?, ?,?,?)",
                object, product, key, content.length, content.length, checksum, actor, Timestamp.from(now), Timestamp.from(now.plusSeconds(300)), Timestamp.from(now));
        jdbc.update("INSERT INTO product_media(id,product_id,kind,display_object_id,sort_order,is_primary,created_at) VALUES(?,?,'IMAGE',?,0,true,?)", media, product, object, Timestamp.from(now));
        jdbc.update("INSERT INTO product_media_translations(media_id,locale,alt_text) VALUES(?, 'vi', 'Vòng ngọc lục bảo'), (?, 'en', 'Emerald jade bangle')", media, media);
    }

    private void discovery(UUID product, String gemstone, String productType, String grade, String color, String origin, String treatment) {
        jdbc.update("INSERT INTO product_discovery_profiles(product_id,gemstone_type_code,product_type_code) VALUES(?,?,?)", product, gemstone, productType);
        jdbc.update("INSERT INTO product_discovery_attributes(product_id,attribute_key,value_code) VALUES(?,?,?),(?,?,?),(?,?,?),(?,?,?)",
                product, "GRADE", grade, product, "COLOR", color, product, "ORIGIN", origin, product, "TREATMENT", treatment);
    }
}
