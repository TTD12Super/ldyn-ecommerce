package com.ldyn.catalog;

import com.ldyn.catalog.domain.CatalogPage;
import com.ldyn.catalog.domain.ProductStatus;
import com.ldyn.catalog.infrastructure.CatalogRepository;
import com.ldyn.catalog.support.CatalogPostgresSupport;
import jakarta.persistence.EntityManagerFactory;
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

class CatalogPersistenceIT extends CatalogPostgresSupport {
    @Autowired Flyway flyway;
    @Autowired EntityManagerFactory entityManagers;
    @Autowired DataSource dataSource;
    @Autowired CatalogRepository catalog;

    @Test void emptyPostgresMigratesWithValidationNumericMoneyAndRequiredIndexes() {
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("16");
        assertThat(entityManagers.getProperties()).containsEntry("hibernate.hbm2ddl.auto", "validate");
        assertThat(jdbc.queryForList("SELECT table_name FROM information_schema.tables WHERE table_schema='public'", String.class))
                .contains("products", "product_translations", "categories", "category_translations",
                        "collections", "collection_translations", "product_categories", "product_collections");
        var price = jdbc.queryForMap("SELECT data_type,numeric_precision,numeric_scale FROM information_schema.columns "
                + "WHERE table_schema='public' AND table_name='products' AND column_name='selling_price_vnd'");
        assertThat(price.get("data_type")).isEqualTo("numeric");
        assertThat(((Number) price.get("numeric_precision")).intValue()).isEqualTo(15);
        assertThat(((Number) price.get("numeric_scale")).intValue()).isZero();
        assertThat(jdbc.queryForList("SELECT indexname FROM pg_indexes WHERE schemaname='public'", String.class))
                .contains("uk_products_sku", "uk_products_slug", "ix_products_status_created", "uk_categories_slug", "uk_collections_slug");
        UUID id = rawProduct("DEFAULT", "default-status");
        assertThat(jdbc.queryForObject("SELECT status FROM products WHERE id=?", String.class, id)).isEqualTo("DRAFT");
        assertThat(jdbc.queryForObject("SELECT created_at IS NOT NULL AND updated_at IS NOT NULL FROM products WHERE id=?", Boolean.class, id)).isTrue();
    }

    @Test void v3UpgradePreservesIdentityAndRolesAndCanBeValidatedRepeatedly() {
        String schema = "catalog_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        var old = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("3").load();
        old.migrate();
        UUID user = UUID.randomUUID();
        try {
            jdbc.update("INSERT INTO " + schema + ".users(id,email,email_verified) VALUES(?,'catalog-upgrade@example.com',true)", user);
            jdbc.update("INSERT INTO " + schema + ".user_roles(user_id,role_code,assigned_at) VALUES(?,'ADMIN',CURRENT_TIMESTAMP)", user);
            var upgrade = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("4").load();
            assertThat(upgrade.migrate().migrationsExecuted).isEqualTo(1);
            assertThat(upgrade.migrate().migrationsExecuted).isZero();
            assertThat(upgrade.validateWithResult().validationSuccessful).isTrue();
            assertThat(jdbc.queryForObject("SELECT email FROM " + schema + ".users WHERE id=?", String.class, user)).isEqualTo("catalog-upgrade@example.com");
            assertThat(jdbc.queryForList("SELECT role_code FROM " + schema + ".user_roles WHERE user_id=?", String.class, user)).containsExactly("ADMIN");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM " + schema + ".products", Integer.class)).isZero();
        } finally {
            // Only the disposable, randomly named test schema is removed; never application schemas.
            jdbc.execute("DROP SCHEMA " + schema + " CASCADE");
        }
    }

    @Test void uniqueProductAndTaxonomyIdentitiesAreEnforcedByPostgres() {
        rawProduct("IDENTITY", "identity");
        assertThatThrownBy(() -> rawProduct("IDENTITY", "other-slug")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> rawProduct("OTHER-SKU", "identity")).isInstanceOf(DataIntegrityViolationException.class);
        for (String table : List.of("categories", "collections")) {
            jdbc.update("INSERT INTO " + table + "(id,slug) VALUES(?,?)", UUID.randomUUID(), "unique-group");
            assertThatThrownBy(() -> jdbc.update("INSERT INTO " + table + "(id,slug) VALUES(?,?)", UUID.randomUUID(), "unique-group"))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM products", Integer.class)).isEqualTo(1);
    }

    @Test void databaseRejectsInvalidStatusPriceAndMissingRequiredValues() {
        UUID id = rawProduct("VALID", "valid-product");
        for (String status : List.of("SOLD", "UNKNOWN", "")) {
            assertThatThrownBy(() -> jdbc.update("UPDATE products SET status=? WHERE id=?", status, id)).isInstanceOf(DataIntegrityViolationException.class);
        }
        for (BigDecimal price : List.of(BigDecimal.ZERO, new BigDecimal("-1"), new BigDecimal("1000000000000000"))) {
            assertThatThrownBy(() -> jdbc.update("UPDATE products SET selling_price_vnd=? WHERE id=?", price, id)).isInstanceOf(DataIntegrityViolationException.class);
        }
        for (String column : List.of("sku", "slug", "status", "selling_price_vnd", "created_at", "updated_at")) {
            assertThatThrownBy(() -> jdbc.update("UPDATE products SET " + column + "=NULL WHERE id=?", id)).isInstanceOf(DataIntegrityViolationException.class);
        }
        assertThatThrownBy(() -> jdbc.update("UPDATE products SET sku=' ' WHERE id=?", id)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE products SET slug=' ' WHERE id=?", id)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.queryForObject("SELECT selling_price_vnd FROM products WHERE id=?", BigDecimal.class, id)).isEqualByComparingTo("12500000");
    }

    @Test void allTranslationTablesEnforceLocalesUniquenessNamesAndOwnerForeignKeys() {
        UUID product = rawProduct("TRANSLATIONS", "translations");
        UUID category = UUID.randomUUID(), collection = UUID.randomUUID();
        jdbc.update("INSERT INTO categories(id,slug) VALUES(?,'translation-category')", category);
        jdbc.update("INSERT INTO collections(id,slug) VALUES(?,'translation-collection')", collection);
        var owners = Map.of("product", product, "category", category, "collection", collection);
        for (String owner : List.of("product", "category", "collection")) {
            String insert = "INSERT INTO " + owner + "_translations(" + owner + "_id,locale,name) VALUES(?,?,?)";
            UUID id = owners.get(owner);
            jdbc.update(insert, id, "vi", "Tên tiếng Việt");
            jdbc.update(insert, id, "en", "English name");
            assertThatThrownBy(() -> jdbc.update(insert, id, "vi", "Duplicate")).isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(insert, id, "fr", "Unsupported")).isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(insert, UUID.randomUUID(), "vi", "Orphan")).isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update("UPDATE " + owner + "_translations SET name=' ' WHERE " + owner + "_id=? AND locale='vi'", id))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM " + owner + "_translations WHERE " + owner + "_id=?", Integer.class, id)).isEqualTo(2);
        }
    }

    @Test void productRelationshipsEnforceUniqueMembershipAndForeignKeyIntegrity() {
        UUID product = rawProduct("RELATIONS", "relations");
        for (String kind : List.of("category", "collection")) {
            String parent = kind.equals("category") ? "categories" : "collections";
            String join = kind.equals("category") ? "product_categories" : "product_collections";
            UUID first = UUID.randomUUID(), second = UUID.randomUUID();
            jdbc.update("INSERT INTO " + parent + "(id,slug) VALUES(?,?)", first, "first");
            jdbc.update("INSERT INTO " + parent + "(id,slug) VALUES(?,?)", second, "second");
            String insert = "INSERT INTO " + join + "(product_id," + kind + "_id) VALUES(?,?)";
            jdbc.update(insert, product, first); jdbc.update(insert, product, second);
            assertThatThrownBy(() -> jdbc.update(insert, product, first)).isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(insert, UUID.randomUUID(), first)).isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(insert, product, UUID.randomUUID())).isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update("DELETE FROM " + parent + " WHERE id=?", first)).isInstanceOf(DataIntegrityViolationException.class);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM " + join + " WHERE product_id=?", Integer.class, product)).isEqualTo(2);
        }
        assertThatThrownBy(() -> jdbc.update("DELETE FROM products WHERE id=?", product)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test void repositoryQueriesReflectCommittedLifecycleAndNeverExposeUnpublishedRows() throws Exception {
        var admin = admin();
        var first = createProduct(admin, product("DRAFT", "draft"));
        var second = createProduct(admin, product("PUBLISHED", "published"));
        var third = createProduct(admin, product("ARCHIVED", "archived"));
        publish(admin, second);
        assertThat(admin.postJson("/api/v1/admin/products/" + third.get("id").asText() + "/archive", Map.of()).getStatus()).isEqualTo(200);
        var page = CatalogPage.parse("0", "20", "slug,asc", true);
        assertThat(catalog.productCount(false)).isEqualTo(3);
        assertThat(catalog.productCount(true)).isEqualTo(1);
        assertThat(catalog.adminProducts(page)).extracting(CatalogRepository.ProductRow::status)
                .containsExactlyInAnyOrder(ProductStatus.DRAFT, ProductStatus.PUBLISHED, ProductStatus.ARCHIVED);
        for (String locale : List.of("vi", "en")) {
            assertThat(catalog.publicProducts(page, locale)).hasSize(1)
                    .allSatisfy(row -> assertThat(row.product().status()).isEqualTo(ProductStatus.PUBLISHED));
            assertThat(catalog.publicProduct("published", locale)).isPresent();
            assertThat(catalog.publicProduct("draft", locale)).isEmpty();
            assertThat(catalog.publicProduct("archived", locale)).isEmpty();
        }
        assertThat(catalog.product(UUID.fromString(first.get("id").asText()), false).orElseThrow().status()).isEqualTo(ProductStatus.DRAFT);
    }

    @Test void translationWriteFailureRollsBackTheEntireCreateAndUpdateTransaction() throws Exception {
        var admin = admin();
        UUID category = createTaxonomy(admin, "categories", "rollback-category");
        UUID collection = createTaxonomy(admin, "collections", "rollback-collection");
        var original = product("ORIGINAL", "original");
        // One locale allows a later test-only database constraint to reject a valid second translation.
        original.put("translations", List.of(Map.of("locale", "vi", "name", "Tên ban đầu", "description", "Mô tả ban đầu")));
        original.put("categoryIds", List.of(category)); original.put("collectionIds", List.of(collection));
        String id = createProduct(admin, original).get("id").asText();
        jdbc.execute("ALTER TABLE product_translations ADD CONSTRAINT test_catalog_translation_failure CHECK (locale <> 'en')");
        try {
            var create = admin.postJson("/api/v1/admin/products", product("ROLLBACK", "rollback"));
            assertThat(create.getStatus()).isBetween(400, 599);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM products", Integer.class)).isEqualTo(1);
            var change = product("CHANGED", "original");
            change.put("sellingPriceVnd", new BigDecimal("20000000"));
            var update = admin.putJson("/api/v1/admin/products/" + id, change);
            assertThat(update.getStatus()).isBetween(400, 599);
            var stored = admin.json(admin.getPath("/api/v1/admin/products/" + id));
            assertThat(stored.get("sku").asText()).isEqualTo("ORIGINAL");
            assertThat(stored.get("sellingPriceVnd").decimalValue()).isEqualByComparingTo("12500000");
            assertThat(stored.get("translations")).hasSize(1);
            assertThat(stored.get("translations").get(0).get("name").asText()).isEqualTo("Tên ban đầu");
            assertThat(stored.get("categoryIds").get(0).asText()).isEqualTo(category.toString());
            assertThat(stored.get("collectionIds").get(0).asText()).isEqualTo(collection.toString());
        } finally {
            jdbc.execute("ALTER TABLE product_translations DROP CONSTRAINT test_catalog_translation_failure");
        }
    }

    @Test @Timeout(30) void concurrentPublishAllowsOnlyOneLifecycleTransition() throws Exception {
        var admin = admin();
        String id = createProduct(admin, product("RACE", "publish-race")).get("id").asText();
        var first = browser(); first.session(admin.session());
        var second = browser(); second.session(admin.session());
        var barrier = new CyclicBarrier(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var a = executor.submit(() -> { barrier.await(); return first.postJson("/api/v1/admin/products/" + id + "/publish", Map.of()); });
            var b = executor.submit(() -> { barrier.await(); return second.postJson("/api/v1/admin/products/" + id + "/publish", Map.of()); });
            var left = a.get(); var right = b.get();
            assertThat(List.of(left.getStatus(), right.getStatus())).containsExactlyInAnyOrder(200, 409);
            error(left.getStatus() == 409 ? left : right, 409, "INVALID_PRODUCT_STATE");
        }
        assertThat(jdbc.queryForObject("SELECT status FROM products WHERE id=?", String.class, UUID.fromString(id))).isEqualTo("PUBLISHED");
    }

    @Test @Timeout(30) void concurrentPublishAndDraftEditCannotExposeIncompleteContent() throws Exception {
        var admin = admin();
        String id = createProduct(admin, product("EDIT-RACE", "edit-race")).get("id").asText();
        var publisher = browser(); publisher.session(admin.session());
        var editor = browser(); editor.session(admin.session());
        var incomplete = product("EDIT-RACE", "edit-race"); incomplete.put("translations", List.of());
        var barrier = new CyclicBarrier(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var publish = executor.submit(() -> { barrier.await(); return publisher.postJson("/api/v1/admin/products/" + id + "/publish", Map.of()); });
            var edit = executor.submit(() -> { barrier.await(); return editor.putJson("/api/v1/admin/products/" + id, incomplete); });
            var publishResult = publish.get(); var editResult = edit.get();
            if (publishResult.getStatus() == 200) {
                error(editResult, 409, "INVALID_PRODUCT_STATE");
                assertThat(jdbc.queryForObject("SELECT count(*) FROM product_translations WHERE product_id=?", Integer.class, UUID.fromString(id))).isEqualTo(2);
                assertThat(catalog.publicProduct("edit-race", "vi")).isPresent();
                assertThat(catalog.publicProduct("edit-race", "en")).isPresent();
            } else {
                error(publishResult, 400, "CATALOG_VALIDATION_FAILED");
                assertThat(editResult.getStatus()).isEqualTo(200);
                assertThat(jdbc.queryForObject("SELECT status FROM products WHERE id=?", String.class, UUID.fromString(id))).isEqualTo("DRAFT");
                assertThat(catalog.publicProduct("edit-race", "vi")).isEmpty();
                assertThat(catalog.publicProduct("edit-race", "en")).isEmpty();
            }
        }
    }

    private UUID rawProduct(String sku, String slug) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO products(id,sku,slug,selling_price_vnd) VALUES(?,?,?,?)", id, sku, slug, new BigDecimal("12500000"));
        return id;
    }
}
