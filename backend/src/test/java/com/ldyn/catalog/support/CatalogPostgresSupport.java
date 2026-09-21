package com.ldyn.catalog.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.ldyn.identity.application.RoleService;
import com.ldyn.identity.support.AuthPostgresSupport;
import com.ldyn.identity.support.MockBrowser;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.assertj.core.api.Assertions.assertThat;

/** Catalog fixtures use actual registration, verification, persistent sessions and CSRF. */
public abstract class CatalogPostgresSupport extends AuthPostgresSupport {
    @Autowired private RoleService roles;

    @BeforeEach void cleanCatalogState() {
        for (String table : List.of("product_discovery_attributes", "product_discovery_profiles", "certificate_attachments", "product_media_translations", "product_media", "stored_objects", "product_certificates")) {
            jdbc.update("DELETE FROM " + table);
        }
        for (String table : List.of("gemological_profiles", "jewelry_attributes", "product_categories", "product_collections", "product_translations",
                "category_translations", "collection_translations", "products", "categories", "collections")) {
            jdbc.update("DELETE FROM " + table);
        }
    }

    protected MockBrowser browser() { return new MockBrowser(mvc, mapper); }

    protected MockBrowser admin() throws Exception {
        String email = "catalog-admin@example.com";
        verifiedCustomer(email);
        UUID id = jdbc.queryForObject("SELECT id FROM users WHERE email=?", UUID.class, email);
        roles.bootstrap(id, "catalog-test-operator");
        return loggedIn(email);
    }

    protected MockBrowser loggedIn(String email) throws Exception {
        var client = browser();
        assertThat(client.postJson("/api/v1/auth/login", loginBody(email)).getStatus()).isEqualTo(200);
        return client;
    }

    protected Map<String, Object> product(String sku, String slug) {
        var body = new LinkedHashMap<String, Object>();
        body.put("sku", sku);
        body.put("slug", slug);
        body.put("sellingPriceVnd", new BigDecimal("12500000"));
        body.put("translations", List.of(
                Map.of("locale", "vi", "name", "Vòng ngọc " + sku, "description", "Mô tả tiếng Việt",
                        "seoTitle", "Vòng ngọc LDYN", "seoDescription", "Nội dung tiếng Việt"),
                Map.of("locale", "en", "name", "Jade bangle " + sku, "description", "English description",
                        "seoTitle", "LDYN jade bangle", "seoDescription", "English content")));
        body.put("categoryIds", List.of());
        body.put("collectionIds", List.of());
        return body;
    }

    protected Map<String, Object> taxonomy(String slug) {
        return Map.of("slug", slug, "translations", List.of(
                Map.of("locale", "vi", "name", "Nhóm " + slug, "description", "Mô tả nhóm"),
                Map.of("locale", "en", "name", "Group " + slug, "description", "Group description")));
    }

    protected JsonNode createProduct(MockBrowser client, Map<String, Object> body) throws Exception {
        var response = client.postJson("/api/v1/admin/products", body);
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(201);
        return client.json(response);
    }

    protected UUID createTaxonomy(MockBrowser client, String kind, String slug) throws Exception {
        var response = client.postJson("/api/v1/admin/" + kind, taxonomy(slug));
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(201);
        return UUID.fromString(client.json(response).get("id").asText());
    }

    protected JsonNode publish(MockBrowser client, JsonNode draft) throws Exception {
        var response = client.postJson("/api/v1/admin/products/" + draft.get("id").asText() + "/publish", Map.of());
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        assertThat(client.json(response).get("status").asText()).isEqualTo("PUBLISHED");
        return client.json(response);
    }

    protected JsonNode error(MockHttpServletResponse response, int status, String code) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(status);
        JsonNode json = mapper.readTree(response.getContentAsString());
        assertThat(json.properties()).extracting(Map.Entry::getKey)
                .containsExactlyInAnyOrder("code", "message", "requestId", "fieldErrors");
        assertThat(json.get("code").asText()).isEqualTo(code);
        assertThat(json.get("message").asText()).isNotBlank();
        assertThat(json.get("requestId").asText()).isEqualTo("auth-contract-test");
        assertThat(json.get("fieldErrors").isArray()).isTrue();
        assertThat(response.getContentAsString()).doesNotContain(
                "password_hash", "token_hash", "SELECT ", "INSERT ", "UPDATE ", "org.postgresql",
                "com.ldyn", "stackTrace", "constraint", "SQLException");
        return json;
    }
}
