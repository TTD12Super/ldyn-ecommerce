package com.ldyn.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.ldyn.catalog.support.CatalogPostgresSupport;
import com.ldyn.identity.support.MockBrowser;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

class CatalogContractIT extends CatalogPostgresSupport {
    @Test void highRiskCatalogChangesCreateAdminAuditEvents() throws Exception {
        var admin = admin();
        var draft = createProduct(admin, product("AUDIT", "audit-product"));
        publish(admin, draft);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM admin_audit_events WHERE resource_type='PRODUCT'", Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT action FROM admin_audit_events WHERE action='PRODUCT_PUBLISHED'", String.class)).isEqualTo("PRODUCT_PUBLISHED");
    }

    @Test void adminCreatesUpdatesPublishesAndArchivesWhilePublicVisibilityStaysRestricted() throws Exception {
        var admin = admin();
        var guest = browser();
        UUID category = createTaxonomy(admin, "categories", "bangles");
        UUID collection = createTaxonomy(admin, "collections", "new-arrivals");
        var body = product("LDYN-001", "jade-bangle");
        body.put("translations", List.of());
        JsonNode draft = createProduct(admin, body);
        String id = draft.get("id").asText();
        assertThat(UUID.fromString(id)).isNotNull();
        assertThat(draft.get("status").asText()).isEqualTo("DRAFT");
        assertThat(draft.get("createdAt").asText()).endsWith("Z");
        error(guest.getPath("/api/v1/products/jade-bangle"), 404, "PRODUCT_NOT_FOUND");
        body = product("LDYN-001", "jade-bangle");
        body.put("categoryIds", List.of(category));
        body.put("collectionIds", List.of(collection));
        var update = admin.putJson("/api/v1/admin/products/" + id, body);
        assertThat(update.getStatus()).isEqualTo(200);
        assertThat(admin.json(update).get("categoryIds").get(0).asText()).isEqualTo(category.toString());
        assertThat(admin.json(update).get("collectionIds").get(0).asText()).isEqualTo(collection.toString());
        assertThat(admin.json(update).get("translations")).hasSize(2);
        publish(admin, draft);
        var detail = guest.getPath("/api/v1/products/jade-bangle");
        assertThat(detail.getStatus()).isEqualTo(200);
        JsonNode vi = guest.json(detail);
        assertThat(vi.get("name").asText()).isEqualTo("Vòng ngọc LDYN-001");
        assertThat(vi.get("price").get("amount").decimalValue()).isEqualByComparingTo("12500000");
        assertThat(vi.get("price").get("currency").asText()).isEqualTo("VND");
        assertThat(vi.has("sellingPriceVnd")).isFalse();
        assertThat(vi.has("translations")).isFalse();
        assertThat(detail.getContentAsString()).doesNotContain("user_roles", "password", "audit", "token");
        assertThat(guest.json(guest.getPath("/api/v1/products/jade-bangle?locale=en")).get("description").asText())
                .isEqualTo("English description");
        assertThat(guest.json(guest.getPath("/api/v1/products?locale=en")).get("items").get(0).get("name").asText())
                .isEqualTo("Jade bangle LDYN-001");
        assertThat(admin.postJson("/api/v1/admin/products/" + id + "/archive", Map.of()).getStatus()).isEqualTo(200);
        error(guest.getPath("/api/v1/products/jade-bangle"), 404, "PRODUCT_NOT_FOUND");
        assertThat(guest.json(guest.getPath("/api/v1/products")).get("items")).isEmpty();
        assertThat(admin.json(admin.getPath("/api/v1/admin/products/" + id)).get("status").asText()).isEqualTo("ARCHIVED");
        error(guest.getPath("/api/v1/products/unknown-slug"), 404, "PRODUCT_NOT_FOUND");
    }

    @Test void everyRoleUsesPublishedOnlyPublicQueriesAndAdminCanInspectAllStates() throws Exception {
        var admin = admin();
        var draft = createProduct(admin, product("DRAFT", "draft-product"));
        var published = createProduct(admin, product("PUBLIC", "public-product"));
        publish(admin, published);
        var archived = createProduct(admin, product("ARCHIVED", "archived-product"));
        assertThat(admin.postJson("/api/v1/admin/products/" + archived.get("id").asText() + "/archive", Map.of()).getStatus()).isEqualTo(200);
        verifiedCustomer("catalog-user@example.com");
        var user = loggedIn("catalog-user@example.com");
        for (MockBrowser client : List.of(browser(), user, admin)) {
            var list = client.getPath("/api/v1/products");
            assertThat(list.getStatus()).isEqualTo(200);
            assertThat(client.json(list).get("items")).hasSize(1);
            assertThat(client.json(list).get("items").get(0).get("slug").asText()).isEqualTo("public-product");
            error(client.getPath("/api/v1/products/draft-product"), 404, "PRODUCT_NOT_FOUND");
            error(client.getPath("/api/v1/products/archived-product"), 404, "PRODUCT_NOT_FOUND");
        }
        var all = admin.json(admin.getPath("/api/v1/admin/products"));
        assertThat(all.get("totalElements").asInt()).isEqualTo(3);
        assertThat(values(all.get("items"), "status")).containsExactlyInAnyOrder("DRAFT", "PUBLISHED", "ARCHIVED");
        assertThat(admin.getPath("/api/v1/admin/products/" + draft.get("id").asText()).getStatus()).isEqualTo(200);
    }

    @Test void adminAuthorizationIsRequiredAcrossEveryCatalogManagementEndpoint() throws Exception {
        verifiedCustomer("catalog-user@example.com");
        var client = browser();
        UUID id = UUID.randomUUID();
        for (int expected : new int[]{401, 403}) {
            String code = expected == 401 ? "AUTHENTICATION_REQUIRED" : "ACCESS_DENIED";
            error(client.getPath("/api/v1/admin/products"), expected, code);
            error(client.getPath("/api/v1/admin/products/" + id), expected, code);
            error(client.postJson("/api/v1/admin/products", product("BLOCKED", "blocked")), expected, code);
            error(client.putJson("/api/v1/admin/products/" + id, product("BLOCKED", "blocked")), expected, code);
            error(client.postJson("/api/v1/admin/products/" + id + "/publish", Map.of()), expected, code);
            error(client.postJson("/api/v1/admin/products/" + id + "/archive", Map.of()), expected, code);
            for (String kind : List.of("categories", "collections")) {
                error(client.postJson("/api/v1/admin/" + kind, taxonomy("blocked")), expected, code);
                error(client.putJson("/api/v1/admin/" + kind + "/" + id, taxonomy("blocked")), expected, code);
            }
            assertThat(client.postJson("/api/v1/auth/login", loginBody("catalog-user@example.com")).getStatus()).isEqualTo(200);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM products", Integer.class)).isZero();
    }

    @Test void csrfCorsAndDefaultDenyRemainEnforced() throws Exception {
        var admin = admin();
        String id = createProduct(admin, product("CSRF", "csrf-product")).get("id").asText();
        for (String path : List.of("/api/v1/admin/products", "/api/v1/admin/products/" + id + "/publish",
                "/api/v1/admin/products/" + id + "/archive", "/api/v1/admin/categories", "/api/v1/admin/collections")) {
            error(admin.send(post(path).contentType("application/json").content("{}")), 403, "ACCESS_DENIED");
        }
        for (String path : List.of("/api/v1/admin/products/" + id, "/api/v1/admin/categories/" + id, "/api/v1/admin/collections/" + id)) {
            error(admin.send(put(path).contentType("application/json").content("{}")), 403, "ACCESS_DENIED");
        }
        error(admin.send(put("/api/v1/admin/products/" + id).header("X-CSRF-TOKEN", "forged")
                .contentType("application/json").content("{}")), 403, "ACCESS_DENIED");
        var preflight = admin.send(options("/api/v1/admin/products/" + id)
                .header("Origin", "http://localhost:5173").header("Access-Control-Request-Method", "PUT")
                .header("Access-Control-Request-Headers", "X-CSRF-TOKEN,Content-Type"));
        assertThat(preflight.getStatus()).isEqualTo(200);
        assertThat(preflight.getHeader("Access-Control-Allow-Origin")).isEqualTo("http://localhost:5173");
        assertThat(preflight.getHeader("Access-Control-Allow-Credentials")).isEqualTo("true");
        assertThat(preflight.getHeader("Access-Control-Allow-Methods")).contains("PUT");
        error(admin.send(options("/api/v1/products").header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "PUT")), 403, "ACCESS_DENIED");
        error(admin.send(options("/api/v1/admin/products/" + id).header("Origin", "https://evil.example")
                .header("Access-Control-Request-Method", "PUT")), 403, "ACCESS_DENIED");
        error(admin.getPath("/api/v1/future-feature"), 403, "ACCESS_DENIED");
        error(admin.postJson("/api/v1/products", product("PUBLIC-WRITE", "public-write")), 403, "ACCESS_DENIED");
    }

    @Test void productAndTaxonomyDuplicatesHaveStableConflictCodes() throws Exception {
        var admin = admin();
        var first = createProduct(admin, product("UNIQUE", "unique-product"));
        var second = createProduct(admin, product("OTHER", "other-product"));
        error(admin.postJson("/api/v1/admin/products", product("UNIQUE", "another-product")), 409, "PRODUCT_SKU_CONFLICT");
        error(admin.postJson("/api/v1/admin/products", product("ANOTHER", "unique-product")), 409, "PRODUCT_SLUG_CONFLICT");
        error(admin.putJson("/api/v1/admin/products/" + second.get("id").asText(), product("UNIQUE", "other-product")),
                409, "PRODUCT_SKU_CONFLICT");
        assertThat(admin.json(admin.getPath("/api/v1/admin/products/" + second.get("id").asText())).get("sku").asText()).isEqualTo("OTHER");
        for (String kind : List.of("categories", "collections")) {
            createTaxonomy(admin, kind, "unique-group");
            error(admin.postJson("/api/v1/admin/" + kind, taxonomy("unique-group")), 409,
                    kind.equals("categories") ? "CATEGORY_SLUG_CONFLICT" : "COLLECTION_SLUG_CONFLICT");
        }
        assertThat(admin.json(admin.getPath("/api/v1/admin/products/" + first.get("id").asText())).get("status").asText()).isEqualTo("DRAFT");
    }

    @Test void taxonomyUpdatesRemainBilingualAndPublicListsArePaginated() throws Exception {
        var admin = admin();
        var guest = browser();
        for (String kind : List.of("categories", "collections")) {
            UUID id = createTaxonomy(admin, kind, "first-group");
            createTaxonomy(admin, kind, "second-group");
            var updated = Map.of("slug", "first-group", "translations", List.of(
                    Map.of("locale", "vi", "name", "Tên đã sửa", "description", "Mô tả đã sửa"),
                    Map.of("locale", "en", "name", "Updated group", "description", "Updated description")));
            assertThat(admin.putJson("/api/v1/admin/" + kind + "/" + id, updated).getStatus()).isEqualTo(200);
            assertThat(guest.json(guest.getPath("/api/v1/" + kind + "/first-group")).get("name").asText()).isEqualTo("Tên đã sửa");
            var english = guest.json(guest.getPath("/api/v1/" + kind + "/first-group?locale=en"));
            assertThat(english.get("name").asText()).isEqualTo("Updated group");
            assertThat(english.properties()).extracting(Map.Entry::getKey).containsExactlyInAnyOrder("id", "slug", "name", "description");
            var page = guest.json(guest.getPath("/api/v1/" + kind + "?page=1&size=1&sort=slug,asc"));
            assertThat(page.get("totalElements").asInt()).isEqualTo(2);
            assertThat(page.get("items")).hasSize(1);
            assertThat(page.get("items").get(0).get("slug").asText()).isEqualTo("second-group");
            error(guest.getPath("/api/v1/" + kind + "/missing"), 404,
                    kind.equals("categories") ? "CATEGORY_NOT_FOUND" : "COLLECTION_NOT_FOUND");
            error(admin.putJson("/api/v1/admin/" + kind + "/" + UUID.randomUUID(), taxonomy("missing")), 404,
                    kind.equals("categories") ? "CATEGORY_NOT_FOUND" : "COLLECTION_NOT_FOUND");
            error(admin.putJson("/api/v1/admin/" + kind + "/" + id, taxonomy("changed-slug")), 400, "CATALOG_VALIDATION_FAILED");
        }
    }

    @Test void productPagesHaveBoundedMetadataAllowlistedSortsAndStableTieBreakers() throws Exception {
        var admin = admin();
        var guest = browser();
        for (String name : List.of("charlie", "alpha", "bravo")) publish(admin, createProduct(admin, product(name, name)));
        var defaultPage = guest.json(guest.getPath("/api/v1/products"));
        assertThat(defaultPage.properties()).extracting(Map.Entry::getKey)
                .containsExactlyInAnyOrder("items", "page", "size", "totalElements", "totalPages");
        assertThat(defaultPage.get("page").asInt()).isZero();
        assertThat(defaultPage.get("size").asInt()).isEqualTo(20);
        assertThat(defaultPage.get("totalElements").asInt()).isEqualTo(3);
        assertThat(defaultPage.get("totalPages").asInt()).isEqualTo(1);
        var sorted = guest.json(guest.getPath("/api/v1/products?sort=slug,asc&size=2"));
        assertThat(values(sorted.get("items"), "slug")).containsExactly("alpha", "bravo");
        assertThat(sorted.get("totalPages").asInt()).isEqualTo(2);
        assertThat(values(guest.json(guest.getPath("/api/v1/products?sort=slug,asc&size=2&page=1")).get("items"), "slug"))
                .containsExactly("charlie");
        assertThat(guest.json(guest.getPath("/api/v1/products?page=99")).get("items")).isEmpty();
        for (String sort : List.of("createdAt,asc", "createdAt,desc", "sellingPriceVnd,asc", "sellingPriceVnd,desc")) {
            var ids = new ArrayList<String>();
            for (int page = 0; page < 3; page++) {
                String path = "/api/v1/products?sort=" + sort + "&size=1&page=" + page;
                var first = guest.json(guest.getPath(path));
                assertThat(guest.json(guest.getPath(path))).isEqualTo(first);
                ids.add(first.get("items").get(0).get("id").asText());
            }
            assertThat(ids).doesNotHaveDuplicates().hasSize(3);
        }
    }

    @Test void malformedPaginationAndUnsupportedLocalesAreStableValidationErrors() throws Exception {
        var guest = browser();
        for (String kind : List.of("products", "categories", "collections")) {
            for (String query : List.of("page=-1", "page=nope", "page=2147483648", "size=0", "size=-1", "size=101",
                    "sort=password,asc", "sort=slug,sideways", "sort=slug,asc,extra", "sort=slug;DROP")) {
                error(guest.getPath("/api/v1/" + kind + "?" + query), 400, "CATALOG_VALIDATION_FAILED");
            }
            for (String suffix : List.of("", "/missing")) {
                error(guest.getPath("/api/v1/" + kind + suffix + "?locale=fr"), 400, "UNSUPPORTED_LOCALE");
                error(guest.getPath("/api/v1/" + kind + suffix + "?locale=EN"), 400, "UNSUPPORTED_LOCALE");
            }
        }
        var admin = admin();
        error(admin.getPath("/api/v1/admin/products?size=101"), 400, "CATALOG_VALIDATION_FAILED");
    }

    @Test void priceIdentityAndTranslationValidationRejectInvalidInputWithoutPersistence() throws Exception {
        var admin = admin();
        for (BigDecimal price : List.of(BigDecimal.ZERO, new BigDecimal("-1"), new BigDecimal("1.25"), new BigDecimal("1000000000000000"))) {
            var body = product("PRICE", "price"); body.put("sellingPriceVnd", price);
            error(admin.postJson("/api/v1/admin/products", body), 400, "CATALOG_VALIDATION_FAILED");
        }
        for (String field : List.of("sku", "slug", "sellingPriceVnd")) {
            var body = product("REQUIRED", "required"); body.remove(field);
            error(admin.postJson("/api/v1/admin/products", body), 400, "CATALOG_VALIDATION_FAILED");
        }
        for (String slug : List.of("", " ", "Uppercase", "two words", "slash/path", "a--b", "-start", "end-", "x".repeat(161))) {
            error(admin.postJson("/api/v1/admin/products", product("INVALID", slug)), 400, "CATALOG_VALIDATION_FAILED");
        }
        for (String sku : List.of(" ", "x".repeat(65))) {
            error(admin.postJson("/api/v1/admin/products", product(sku, "invalid-sku")), 400, "CATALOG_VALIDATION_FAILED");
        }
        for (var translation : List.of(Map.of("locale", "vi", "name", " "), Map.of("locale", "vi", "name", "x".repeat(201)),
                Map.of("locale", "vi", "name", "name", "description", "x".repeat(10001)),
                Map.of("locale", "vi", "name", "name", "seoTitle", "x".repeat(201)),
                Map.of("locale", "vi", "name", "name", "seoDescription", "x".repeat(501)))) {
            var body = product("TRANSLATION", "translation"); body.put("translations", List.of(translation));
            error(admin.postJson("/api/v1/admin/products", body), 400, "CATALOG_VALIDATION_FAILED");
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM products", Integer.class)).isZero();
    }

    @Test void publishingRequiresActualBilingualContentAndTranslationsCannotDuplicateLocales() throws Exception {
        var admin = admin();
        for (var translations : List.of(List.of(), List.of(Map.of("locale", "vi", "name", "Chỉ tiếng Việt", "description", "Mô tả")),
                List.of(Map.of("locale", "vi", "name", "Tên"), Map.of("locale", "en", "name", "Name")))) {
            var body = product("PARTIAL-" + translations.size(), "partial-" + translations.size());
            body.put("translations", translations);
            String id = createProduct(admin, body).get("id").asText();
            error(admin.postJson("/api/v1/admin/products/" + id + "/publish", Map.of()), 400, "CATALOG_VALIDATION_FAILED");
            assertThat(admin.json(admin.getPath("/api/v1/admin/products/" + id)).get("status").asText()).isEqualTo("DRAFT");
        }
        var duplicate = product("DUP-LOCALE", "duplicate-locale");
        duplicate.put("translations", List.of(Map.of("locale", "vi", "name", "Một"), Map.of("locale", "vi", "name", "Hai")));
        error(admin.postJson("/api/v1/admin/products", duplicate), 400, "CATALOG_VALIDATION_FAILED");
        var unsupported = product("BAD-LOCALE", "unsupported-locale");
        unsupported.put("translations", List.of(Map.of("locale", "fr", "name", "Nom")));
        error(admin.postJson("/api/v1/admin/products", unsupported), 400, "UNSUPPORTED_LOCALE");
        for (String kind : List.of("categories", "collections")) {
            error(admin.postJson("/api/v1/admin/" + kind, Map.of("slug", "bad-group", "translations", List.of())), 400, "CATALOG_VALIDATION_FAILED");
            error(admin.postJson("/api/v1/admin/" + kind, Map.of("slug", "bad-group", "translations", List.of(Map.of("locale", "fr", "name", "Nom")))),
                    400, "UNSUPPORTED_LOCALE");
        }
    }

    @Test void missingAssociationsDoNotLeavePartialProductsOrReplaceExistingAssignments() throws Exception {
        var admin = admin();
        UUID category = createTaxonomy(admin, "categories", "existing-category");
        UUID collection = createTaxonomy(admin, "collections", "existing-collection");
        var original = product("ASSOCIATIONS", "associations");
        original.put("categoryIds", List.of(category)); original.put("collectionIds", List.of(collection));
        String id = createProduct(admin, original).get("id").asText();
        for (String field : List.of("categoryIds", "collectionIds")) {
            String code = field.equals("categoryIds") ? "CATEGORY_NOT_FOUND" : "COLLECTION_NOT_FOUND";
            var invalid = product("MISSING", "missing-references"); invalid.put(field, List.of(UUID.randomUUID()));
            error(admin.postJson("/api/v1/admin/products", invalid), 404, code);
            invalid = product("CHANGED", "associations"); invalid.put(field, List.of(UUID.randomUUID()));
            error(admin.putJson("/api/v1/admin/products/" + id, invalid), 404, code);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM products", Integer.class)).isEqualTo(1);
            JsonNode preserved = admin.json(admin.getPath("/api/v1/admin/products/" + id));
            assertThat(preserved.get("sku").asText()).isEqualTo("ASSOCIATIONS");
            assertThat(preserved.get("categoryIds").get(0).asText()).isEqualTo(category.toString());
            assertThat(preserved.get("collectionIds").get(0).asText()).isEqualTo(collection.toString());
        }
        var cleared = product("ASSOCIATIONS", "associations");
        assertThat(admin.putJson("/api/v1/admin/products/" + id, cleared).getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM product_categories", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM product_collections", Integer.class)).isZero();
    }

    @Test void lifecycleCannotBeAssignedDirectlyOrChangedThroughUnsupportedTransitions() throws Exception {
        var admin = admin();
        for (String field : List.of("status", "id", "createdAt", "currency", "roles")) {
            var body = product("ASSIGN", "mass-assignment"); body.put(field, "PUBLISHED");
            error(admin.postJson("/api/v1/admin/products", body), 400, "CATALOG_VALIDATION_FAILED");
        }
        var body = product("LIFECYCLE", "lifecycle");
        JsonNode draft = createProduct(admin, body);
        String path = "/api/v1/admin/products/" + draft.get("id").asText();
        error(admin.putJson(path, product("LIFECYCLE", "changed-slug")), 400, "CATALOG_VALIDATION_FAILED");
        publish(admin, draft);
        error(admin.putJson(path, body), 409, "INVALID_PRODUCT_STATE");
        error(admin.postJson(path + "/publish", Map.of()), 409, "INVALID_PRODUCT_STATE");
        assertThat(admin.postJson(path + "/archive", Map.of()).getStatus()).isEqualTo(200);
        error(admin.putJson(path, body), 409, "INVALID_PRODUCT_STATE");
        error(admin.postJson(path + "/publish", Map.of()), 409, "INVALID_PRODUCT_STATE");
        error(admin.postJson(path + "/archive", Map.of()), 409, "INVALID_PRODUCT_STATE");
        String absent = "/api/v1/admin/products/" + UUID.randomUUID();
        error(admin.getPath(absent), 404, "PRODUCT_NOT_FOUND");
        error(admin.putJson(absent, body), 404, "PRODUCT_NOT_FOUND");
        error(admin.postJson(absent + "/publish", Map.of()), 404, "PRODUCT_NOT_FOUND");
        error(admin.postJson(absent + "/archive", Map.of()), 404, "PRODUCT_NOT_FOUND");
    }

    private List<String> values(JsonNode items, String field) {
        return StreamSupport.stream(items.spliterator(), false).map(item -> item.get(field).asText()).toList();
    }
}
