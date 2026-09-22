package com.ldyn.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.ldyn.catalog.support.CatalogPostgresSupport;
import com.ldyn.identity.support.MockBrowser;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.assertj.core.api.Assertions.assertThat;

class ProductDiscoveryIT extends CatalogPostgresSupport {
    @Autowired DataSource dataSource;

    @Test void searchesAndCombinesNormalizedFiltersWithoutLeakingUnpublishedProducts() throws Exception {
        var admin = admin(); var guest = browser();
        UUID bangles = createTaxonomy(admin, "categories", "bangles");
        UUID premium = createTaxonomy(admin, "collections", "premium-jade");
        UUID everyday = createTaxonomy(admin, "collections", "everyday");

        JsonNode green = create(admin, "DISC-1", "green-piece", "Vòng ngọc xanh", "Emerald bangle", "20000000", bangles, premium);
        attributes(green, "jadeite", "green", "TRANSLUCENT", "none", "A", "myanmar", "BANGLE", "56", null);
        certificate(green, "GIA", true);
        primaryMedia(green);
        publish(admin, green);

        JsonNode lavender = create(admin, "DISC-2", "lavender-piece", "Vòng ngọc tím", "Lavender bangle", "30000000", bangles, everyday);
        attributes(lavender, "jadeite", "lavender", "OPAQUE", "bleached", "B", null, "BANGLE", "58", null);
        certificate(lavender, "Private Lab", false);
        publish(admin, lavender);

        JsonNode beads = create(admin, "DISC-3", "nephrite-beads", "Vòng hạt ngọc bích", "Nephrite beads", "15000000", bangles, premium);
        attributes(beads, "nephrite", "green", "TRANSLUCENT", null, null, "canada", "BEAD_BRACELET", null, "8");
        certificate(beads, "NGI", true);
        publish(admin, beads);

        JsonNode ring = create(admin, "DISC-4", "agate-ring", "Nhẫn mã não", "Agate ring", "5000000", null, everyday);
        attributes(ring, "agate", "red", "OPAQUE", null, null, null, "RING", null, null);
        publish(admin, ring);
        publish(admin, create(admin, "DISC-5", "plain-product", "Trang sức", "Plain piece", "7000000", null, null));

        JsonNode facets = json(guest, "/api/v1/products/facets?locale=vi");
        assertThat(facets.get("species").toString()).contains("jadeite", "nephrite", "agate");
        assertThat(facets.get("primaryColors").toString()).contains("green", "lavender", "red");
        assertThat(facets.get("jewelryTypes").toString()).contains("BANGLE", "BEAD_BRACELET", "RING");
        assertThat(facets.get("laboratories").toString()).contains("GIA", "NGI").doesNotContain("Private Lab");
        assertThat(facets.get("collections").toString()).contains("premium-jade", "everyday");
        assertThat(facets.get("hasCertificate").toString()).contains("true", "false");

        JsonNode draft = create(admin, "DISC-DRAFT", "draft-match", "Vòng nháp", "Emerald draft", "20000000", bangles, premium);
        attributes(draft, "jadeite", "green", "TRANSLUCENT", "none", "A", "myanmar", "BANGLE", "56", null);
        JsonNode archived = create(admin, "DISC-ARCH", "archived-match", "Vòng lưu trữ", "Emerald archived", "20000000", bangles, premium);
        attributes(archived, "jadeite", "green", "TRANSLUCENT", "none", "A", "myanmar", "BANGLE", "56", null);
        assertThat(admin.postJson("/api/v1/admin/products/" + archived.get("id").asText() + "/archive", Map.of()).getStatus()).isEqualTo(200);

        assertSlugs(guest, "?locale=en&q=Emerald", "green-piece");
        assertSlugs(guest, "?locale=vi&q=Emerald");
        assertSlugs(guest, "?species=jadeite&primaryColor=green&primaryColor=lavender&sort=sellingPriceVnd,asc", "green-piece", "lavender-piece");
        assertSlugs(guest, "?jewelryType=BANGLE&species=jadeite&primaryColor=green&transparency=TRANSLUCENT"
                + "&treatment=none&jadeTreatmentClassification=A&origin=myanmar&innerDiameterMinMm=55&innerDiameterMaxMm=57"
                + "&minPriceVnd=19000000&maxPriceVnd=21000000&hasCertificate=true&laboratory=gia"
                + "&collection=premium-jade&category=bangles", "green-piece");
        assertSlugs(guest, "?jewelryType=BEAD_BRACELET&beadDiameterMinMm=7&beadDiameterMaxMm=9", "nephrite-beads");
        assertSlugs(guest, "?hasCertificate=false&sort=sellingPriceVnd,asc", "agate-ring", "plain-product", "lavender-piece");
        assertSlugs(guest, "?hasCertificate=true&laboratory=ngi", "nephrite-beads");
        assertSlugs(guest, "?collection=premium-jade&species=jadeite", "green-piece");
        assertSlugs(guest, "?collection=does-not-exist");

        JsonNode page = json(guest, "/api/v1/products?sort=sellingPriceVnd,asc&size=2&page=1");
        assertThat(page.get("totalElements").asInt()).isEqualTo(5);
        assertThat(page.get("totalPages").asInt()).isEqualTo(3);
        assertThat(slugs(page)).containsExactly("nephrite-beads", "green-piece");
        JsonNode greenResponse = json(guest, "/api/v1/products?primaryColor=green&species=jadeite").get("items").get(0);
        assertThat(greenResponse.get("primaryMedia").get("url").asText()).startsWith("/api/v1/assets/");
        assertThat(greenResponse.toString()).doesNotContain("object_key", "reportedSnapshot", "laboratory");
    }

    @Test void rejectsMalformedDiscoveryInputWithTheStableErrorEnvelopeAndEscapesWildcards() throws Exception {
        var admin = admin(); var guest = browser();
        publish(admin, create(admin, "PERCENT", "percent-piece", "Trang sức 100_phần", "100_percent piece", "1000000", null, null));
        publish(admin, create(admin, "OTHER", "other-piece", "Trang sức thường", "Ordinary piece", "2000000", null, null));
        assertSlugs(guest, "?q=_", "percent-piece");
        for (String query : List.of(
                "unknown=value", "q=" + "x".repeat(121), "jewelryType=WATCH", "transparency=translucent",
                "minPriceVnd=1.5", "minPriceVnd=-1", "innerDiameterMinMm=0",
                "innerDiameterMinMm=58&innerDiameterMaxMm=56", "hasCertificate=yes",
                "sort=price,asc", "page=-1", "size=101",
                "species=a&species=b&species=c&species=d&species=e&species=f&species=g&species=h&species=i&species=j&species=k")) {
            JsonNode error = error(guest.getPath("/api/v1/products?" + query), 400, "CATALOG_VALIDATION_FAILED");
            assertThat(error.toString()).doesNotContain(query, "SELECT", "products p");
        }
    }

    @Test void supportsControlledGemstoneDiscoveryFiltersAndPublishedOnlyFacets() throws Exception {
        var admin = admin(); var guest = browser();
        JsonNode jade = create(admin, "NEW-JADE", "new-jade", "Jade mới", "New jade", "20000000", null, null);
        discovery(jade, "JADEITE", "BANGLE", Map.of("GRADE", List.of("NEP_BANG"), "COLOR", List.of("YANG_GREEN"), "ORIGIN", List.of("MYANMAR"), "TREATMENT", List.of("A")));
        publish(admin, jade);
        JsonNode ruby = create(admin, "NEW-RUBY", "new-ruby", "Ruby mới", "New ruby", "40000000", null, null);
        discovery(ruby, "RUBY", "RING", Map.of("COLOR", List.of("PINKISH_RED"), "ORIGIN", List.of("MOZAMBIQUE"), "TREATMENT", List.of("HEATED")));
        publish(admin, ruby);
        JsonNode draft = create(admin, "NEW-DRAFT", "new-draft", "Nháp", "Draft", "30000000", null, null);
        discovery(draft, "JADEITE", "BANGLE", Map.of("GRADE", List.of("BANG")));

        JsonNode archived = create(admin, "NEW-ARCHIVED", "new-archived", "Lưu trữ", "Archived", "30000000", null, null);
        discovery(archived, "JADEITE", "BANGLE", Map.of("GRADE", List.of("BANG")));
        jdbc.update("UPDATE products SET status='ARCHIVED' WHERE id=?", UUID.fromString(archived.get("id").asText()));

        assertSlugs(guest, "?gemstoneType=JADEITE&stoneGrade=NEP_BANG&stoneColor=YANG_GREEN&stoneTreatment=A&productType=BANGLE", "new-jade");
        assertSlugs(guest, "?gemstoneType=JADEITE&stoneGrade=NEP_BANG&stoneGrade=BANG", "new-jade");
        assertSlugs(guest, "?gemstoneType=RUBY&stoneColor=PINKISH_RED&stoneTreatment=HEATED&productType=RING", "new-ruby");
        error(guest.getPath("/api/v1/products?gemstoneType=RUBY&stoneGrade=NEP_BANG"), 400, "CATALOG_VALIDATION_FAILED");

        JsonNode facets = json(guest, "/api/v1/products/facets?locale=vi&gemstoneType=JADEITE");
        assertThat(facets.get("gemstones").toString()).contains("JADEITE");
        assertThat(facets.get("grades").toString()).contains("NEP_BANG", "Nếp băng", "\"value\":\"BANG\"", "\"count\":0");
        assertThat(facets.get("gemstones").size()).isEqualTo(com.ldyn.catalog.domain.GemstoneType.values().length);
        assertThat(facets.get("productTypes").size()).isEqualTo(com.ldyn.catalog.domain.ProductType.values().length);
        assertThat(facetCount(facets, "gemstones", "JADEITE")).isEqualTo(1);
        assertThat(facetCount(facets, "gemstones", "RUBY")).isEqualTo(1);
        assertThat(facetCount(facets, "gemstones", "EMERALD")).isZero();
        assertThat(facetCount(facets, "grades", "NEP_BANG")).isEqualTo(1);
        assertThat(facetCount(facets, "grades", "BANG")).isZero();
        assertThat(facetCount(facets, "colors", "LAVENDER")).isZero();
        assertThat(facetCount(facets, "stoneOrigins", "GUATEMALA")).isZero();
        assertThat(facetCount(facets, "stoneTreatments", "B")).isZero();
        assertThat(facetCount(facets, "productTypes", "RING")).isZero();
        assertThat(facets.get("productTypes").toString()).contains("BANGLE", "\"value\":\"RING\"", "\"count\":0");
        JsonNode englishFacets = json(guest, "/api/v1/products/facets?locale=en&gemstoneType=JADEITE");
        assertThat(englishFacets.get("grades").toString()).contains("Icy Glutinous");
        assertThat(englishFacets.get("stoneTreatments").toString()).contains("Type A");
    }

    @Test void adminProductWritePathPersistsControlledDiscoveryWithoutReplacingLegacyFields() throws Exception {
        var admin = admin();
        var body = product("DISC-WRITE", "discovery-write");
        body.put("discovery", Map.of("gemstoneType", "JADEITE", "productType", "BANGLE",
                "grades", List.of("NEP_BANG"), "colors", List.of("YANG_GREEN"),
                "origins", List.of("MYANMAR"), "treatments", List.of("A")));
        JsonNode created = createProduct(admin, body);
        UUID id = UUID.fromString(created.get("id").asText());
        assertThat(jdbc.queryForObject("SELECT gemstone_type_code FROM product_discovery_profiles WHERE product_id=?", String.class, id)).isEqualTo("JADEITE");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM product_discovery_attributes WHERE product_id=?", Integer.class, id)).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM gemological_profiles WHERE product_id=?", Integer.class, id)).isZero();
    }

    private long facetCount(JsonNode facets, String facet, String value) {
        return java.util.stream.StreamSupport.stream(facets.get(facet).spliterator(), false)
                .filter(option -> option.get("value").asText().equals(value)).findFirst().orElseThrow().get("count").asLong();
    }

    private void discovery(JsonNode product, String type, String productType, Map<String, List<String>> attributes) {
        UUID id = UUID.fromString(product.get("id").asText()); Instant now = Instant.now();
        jdbc.update("INSERT INTO product_discovery_profiles(product_id,gemstone_type_code,product_type_code,created_at,updated_at) VALUES(?,?,?,?,?)",
                id, type, productType, Timestamp.from(now), Timestamp.from(now));
        attributes.forEach((key, values) -> values.forEach(value -> jdbc.update("INSERT INTO product_discovery_attributes(product_id,attribute_key,value_code) VALUES(?,?,?)", id, key, value)));
    }

    @Test void v7UpgradesV6AndCreatesOnlyTheMeasuredSearchExtensionAndIndexes() {
        String schema = "search_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        try {
            var old = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("6").load();
            assertThat(old.migrate().migrationsExecuted).isEqualTo(6);
            var upgrade = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("7").load();
            assertThat(upgrade.migrate().migrationsExecuted).isEqualTo(1);
            assertThat(upgrade.validateWithResult().validationSuccessful).isTrue();
            assertThat(jdbc.queryForList("SELECT indexname FROM pg_indexes WHERE schemaname=?", String.class, schema))
                    .contains("ix_products_status_price", "ix_product_translation_name_trgm",
                            "ix_gemology_species", "ix_jewelry_type_inner_diameter",
                            "ix_product_collections_collection_product", "ix_certificates_public_laboratory");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM pg_extension WHERE extname='pg_trgm'", Integer.class)).isEqualTo(1);
        } finally { jdbc.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE"); }
    }

    private JsonNode create(MockBrowser admin, String sku, String slug, String viName, String enName, String price,
            UUID category, UUID collection) throws Exception {
        var body = new LinkedHashMap<String, Object>(product(sku, slug));
        body.put("sellingPriceVnd", new BigDecimal(price));
        body.put("translations", List.of(
                Map.of("locale", "vi", "name", viName, "description", "Mô tả " + viName),
                Map.of("locale", "en", "name", enName, "description", "Description " + enName)));
        body.put("categoryIds", category == null ? List.of() : List.of(category));
        body.put("collectionIds", collection == null ? List.of() : List.of(collection));
        return createProduct(admin, body);
    }

    private void attributes(JsonNode product, String species, String color, String transparency, String treatment,
            String jade, String origin, String type, String inner, String bead) {
        UUID id = UUID.fromString(product.get("id").asText()); Instant now = Instant.now();
        jdbc.update("INSERT INTO gemological_profiles(product_id,species,primary_color,transparency,treatment,jade_treatment_classification,origin,created_at,updated_at) VALUES(?,?,?,?,?,?,?,?,?)",
                id, species, color, transparency, treatment, jade, origin, Timestamp.from(now), Timestamp.from(now));
        jdbc.update("INSERT INTO jewelry_attributes(product_id,jewelry_type,inner_diameter_mm,bead_diameter_mm,created_at,updated_at) VALUES(?,?,?,?,?,?)",
                id, type, inner == null ? null : new BigDecimal(inner), bead == null ? null : new BigDecimal(bead), Timestamp.from(now), Timestamp.from(now));
    }

    private void certificate(JsonNode product, String laboratory, boolean visible) {
        UUID id = UUID.fromString(product.get("id").asText()); Instant now = Instant.now();
        jdbc.update("INSERT INTO product_certificates(id,product_id,laboratory,report_number,publicly_visible,created_at,updated_at) VALUES(?,?,?,?,?,?,?)",
                UUID.randomUUID(), id, laboratory, "REPORT-" + laboratory, visible, Timestamp.from(now), Timestamp.from(now));
    }

    private void primaryMedia(JsonNode product) {
        UUID productId = UUID.fromString(product.get("id").asText());
        UUID object = UUID.randomUUID(), media = UUID.randomUUID(); Instant now = Instant.now();
        UUID actor = jdbc.queryForObject("SELECT id FROM users WHERE email='catalog-admin@example.com'", UUID.class);
        jdbc.update("INSERT INTO stored_objects(id,product_id,object_key,purpose,state,declared_type,declared_size,content_type,size_bytes,checksum_sha256,created_by,created_at,expires_at,finalized_at) VALUES(?,?,?,'PRODUCT_IMAGE','READY','image/png',10,'image/png',10,?,?,?,?,?)",
                object, productId, object.toString().replace("-", ""), "0".repeat(64), actor,
                Timestamp.from(now), Timestamp.from(now.plusSeconds(300)), Timestamp.from(now));
        jdbc.update("INSERT INTO product_media(id,product_id,kind,display_object_id,sort_order,is_primary,created_at) VALUES(?,?,'IMAGE',?,0,true,?)",
                media, productId, object, Timestamp.from(now));
        jdbc.update("INSERT INTO product_media_translations(media_id,locale,alt_text) VALUES(?, 'en', 'Emerald bangle')", media);
    }

    private void assertSlugs(MockBrowser guest, String query, String... expected) throws Exception {
        assertThat(slugs(json(guest, "/api/v1/products" + query))).containsExactly(expected);
    }
    private JsonNode json(MockBrowser guest, String path) throws Exception {
        var response = guest.getPath(path); assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        return guest.json(response);
    }
    private List<String> slugs(JsonNode page) {
        return java.util.stream.StreamSupport.stream(page.get("items").spliterator(), false)
                .map(item -> item.get("slug").asText()).toList();
    }
}
