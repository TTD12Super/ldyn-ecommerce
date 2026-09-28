package com.ldyn.gemology;

import com.ldyn.catalog.support.CatalogPostgresSupport;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import static org.assertj.core.api.Assertions.*;

class GemologyPersistenceIT extends CatalogPostgresSupport {
    @Autowired DataSource dataSource;
    @Autowired Flyway flyway;

    @Test void v4UpgradePreservesPublishedCatalogAndAddsOnlyOptionalTables() {
        String schema = "gemology_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("4").load().migrate();
        try {
            UUID id = UUID.randomUUID();
            jdbc.update("INSERT INTO " + schema + ".products(id,sku,slug,status,selling_price_vnd) VALUES(?,'UPGRADE','upgrade','PUBLISHED',12500000)", id);
            jdbc.update("INSERT INTO " + schema + ".product_translations(product_id,locale,name) VALUES(?,'vi','Tên sản phẩm')", id);
            var upgrade = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).load();
            assertThat(upgrade.migrate().migrationsExecuted).isEqualTo(14);
            assertThat(upgrade.migrate().migrationsExecuted).isZero();
            assertThat(upgrade.validateWithResult().validationSuccessful).isTrue();
            assertThat(jdbc.queryForObject("SELECT status FROM " + schema + ".products WHERE id=?", String.class, id)).isEqualTo("PUBLISHED");
            assertThat(jdbc.queryForObject("SELECT name FROM " + schema + ".product_translations WHERE product_id=?", String.class, id)).isEqualTo("Tên sản phẩm");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM " + schema + ".gemological_profiles", Integer.class)).isZero();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM " + schema + ".jewelry_attributes", Integer.class)).isZero();
        } finally { jdbc.execute("DROP SCHEMA " + schema + " CASCADE"); }
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("18");
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
    }
    @Test void persistsExactDecimalsJsonbAndStableCreationTimeWhenReplacingAndClearing() throws Exception {
        var admin = admin();
        UUID id = UUID.fromString(createProduct(admin, product("STORE", "store")).get("id").asText());
        String url = "/api/v1/admin/products/" + id + "/gemology";
        assertThat(admin.putJson(url, GemologyContractIT.attributes()).getStatus()).isEqualTo(200);
        var created = jdbc.queryForObject("SELECT created_at FROM gemological_profiles WHERE product_id=?", java.time.OffsetDateTime.class, id);
        assertThat(jdbc.queryForObject("SELECT inner_diameter_mm FROM jewelry_attributes WHERE product_id=?", BigDecimal.class, id)).isEqualByComparingTo("56.125");
        assertThat(jdbc.queryForObject("SELECT additional_attributes->>'specificGravity' FROM gemological_profiles WHERE product_id=?", String.class, id)).isEqualTo("3.33");
        var numeric = jdbc.queryForMap("SELECT numeric_precision,numeric_scale FROM information_schema.columns WHERE table_schema='public' AND table_name='jewelry_attributes' AND column_name='inner_diameter_mm'");
        assertThat(((Number) numeric.get("numeric_precision")).intValue()).isEqualTo(12);
        assertThat(((Number) numeric.get("numeric_scale")).intValue()).isEqualTo(3);
        assertThat(admin.putJson(url, Map.of("gemology", Map.of("species", "quartz"))).getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT created_at FROM gemological_profiles WHERE product_id=?", java.time.OffsetDateTime.class, id)).isEqualTo(created);
        assertThat(jdbc.queryForObject("SELECT comments FROM gemological_profiles WHERE product_id=?", String.class, id)).isNull();
        assertThat(jdbc.queryForObject("SELECT additional_attributes::text FROM gemological_profiles WHERE product_id=?", String.class, id)).isEqualTo("{}");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM jewelry_attributes", Integer.class)).isZero();
        assertThat(admin.putJson(url, Map.of()).getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM gemological_profiles", Integer.class)).isZero();
    }
    @Test void postgresEnforcesOwnershipUniqueProfilesTypesAndPositiveMeasurements() throws Exception {
        var admin = admin();
        UUID id = UUID.fromString(createProduct(admin, product("CONSTRAINT", "constraints")).get("id").asText());
        jdbc.update("INSERT INTO gemological_profiles(product_id) VALUES(?)", id);
        jdbc.update("INSERT INTO jewelry_attributes(product_id,jewelry_type) VALUES(?,'BANGLE')", id);
        for (String table : List.of("gemological_profiles", "jewelry_attributes")) {
            String extra = table.equals("jewelry_attributes") ? ",jewelry_type" : "";
            String value = table.equals("jewelry_attributes") ? ",'BANGLE'" : "";
            for (UUID invalid : List.of(id, UUID.randomUUID())) {
                assertThatThrownBy(() -> jdbc.update("INSERT INTO " + table + "(product_id" + extra + ") VALUES(?" + value + ")", invalid))
                        .isInstanceOf(DataIntegrityViolationException.class);
            }
            assertThatThrownBy(() -> jdbc.update("UPDATE " + table + " SET created_at=NULL WHERE product_id=?", id)).isInstanceOf(DataIntegrityViolationException.class);
        }
        for (String assignment : List.of("jewelry_type='UNKNOWN'", "inner_diameter_mm=0", "outer_diameter_mm=-1",
                "width_mm='NaN'", "bead_count=0", "jewelry_type='NECKLACE',inner_diameter_mm=56",
                "inner_diameter_mm=56,outer_diameter_mm=55", "material='" + "x".repeat(81) + "'")) {
            assertThatThrownBy(() -> jdbc.update("UPDATE jewelry_attributes SET " + assignment + " WHERE product_id=?", id)).isInstanceOf(DataIntegrityViolationException.class);
        }
        for (String assignment : List.of("stone_weight_ct=-1", "length_mm=0", "transparency='UNKNOWN'",
                "jade_treatment_classification='D'", "jade_treatment_classification='A'",
                "species='ruby',jade_treatment_classification='A'")) {
            assertThatThrownBy(() -> jdbc.update("UPDATE gemological_profiles SET " + assignment + " WHERE product_id=?", id)).isInstanceOf(DataIntegrityViolationException.class);
        }
        assertThatThrownBy(() -> jdbc.update("DELETE FROM products WHERE id=?", id)).isInstanceOf(DataIntegrityViolationException.class);
    }
    @Test void postgresRejectsNonObjectNestedUnallowlistedAndOversizedExtensions() throws Exception {
        var admin = admin();
        UUID id = UUID.fromString(createProduct(admin, product("JSON", "json")).get("id").asText());
        jdbc.update("INSERT INTO gemological_profiles(product_id) VALUES(?)", id);
        for (String json : List.of("[]", "null", "{\"secret\":1}", "{\"refractiveIndex\":{}}",
                "{\"refractiveIndex\":-1}", "{\"refractiveIndex\":1000000}", "{\"refractiveIndex\":0.0000001}",
                "{\"refractiveIndex\":\"" + "x".repeat(1025) + "\"}")) {
            assertThatThrownBy(() -> jdbc.update("UPDATE gemological_profiles SET additional_attributes=CAST(? AS jsonb) WHERE product_id=?", json, id))
                    .isInstanceOf(org.springframework.dao.DataAccessException.class);
        }
        assertThat(jdbc.queryForObject("SELECT additional_attributes::text FROM gemological_profiles WHERE product_id=?", String.class, id)).isEqualTo("{}");
    }
    @Test void failureInSecondSectionRollsBackFirstSectionAndPreservesBothOldRecords() throws Exception {
        var admin = admin();
        UUID id = UUID.fromString(createProduct(admin, product("ROLLBACK", "rollback-gem")).get("id").asText());
        String url = "/api/v1/admin/products/" + id + "/gemology";
        assertThat(admin.putJson(url, GemologyContractIT.attributes()).getStatus()).isEqualTo(200);
        jdbc.execute("ALTER TABLE jewelry_attributes ADD CONSTRAINT test_gemology_failure CHECK(jewelry_type <> 'NECKLACE')");
        try {
            error(admin.putJson(url, Map.of("gemology", Map.of("species", "quartz"),
                    "jewelry", Map.of("jewelryType", "NECKLACE"))), 409, "GEMOLOGY_CONFLICT");
            assertThat(jdbc.queryForObject("SELECT species FROM gemological_profiles WHERE product_id=?", String.class, id)).isEqualTo("jadeite");
            assertThat(jdbc.queryForObject("SELECT jewelry_type FROM jewelry_attributes WHERE product_id=?", String.class, id)).isEqualTo("BANGLE");
        } finally { jdbc.execute("ALTER TABLE jewelry_attributes DROP CONSTRAINT test_gemology_failure"); }
    }
    @Test @Timeout(30) void gemologyEditAndPublishUseTheSameProductLock() throws Exception {
        var admin = admin();
        String id = createProduct(admin, product("LOCK", "lock-gem")).get("id").asText();
        var publisher = browser(); publisher.session(admin.session());
        var editor = browser(); editor.session(admin.session());
        var barrier = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var publish = pool.submit(() -> { barrier.await(); return publisher.postJson("/api/v1/admin/products/" + id + "/publish", Map.of()); });
            var edit = pool.submit(() -> { barrier.await(); return editor.putJson("/api/v1/admin/products/" + id + "/gemology", GemologyContractIT.attributes()); });
            assertThat(publish.get().getStatus()).isEqualTo(200);
            var response = edit.get();
            assertThat(response.getStatus()).isIn(200, 409);
            if (response.getStatus() == 409) error(response, 409, "INVALID_PRODUCT_STATE");
            int expected = response.getStatus() == 200 ? 1 : 0;
            assertThat(jdbc.queryForObject("SELECT count(*) FROM gemological_profiles", Integer.class)).isEqualTo(expected);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM jewelry_attributes", Integer.class)).isEqualTo(expected);
        }
    }
}
