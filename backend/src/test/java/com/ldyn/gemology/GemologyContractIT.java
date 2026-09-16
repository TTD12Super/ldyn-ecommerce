package com.ldyn.gemology;

import com.ldyn.catalog.support.CatalogPostgresSupport;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

class GemologyContractIT extends CatalogPostgresSupport {
    static Map<String, Object> attributes() {
        return Map.of("gemology", Map.of("species", "Fei Cui", "jadeTreatmentClassification", "A",
                        "stoneWeightCt", 12.125, "comments", "Admin context", "additionalAttributes", Map.of("specificGravity", 3.33)),
                "jewelry", Map.of("jewelryType", "BANGLE", "innerDiameterMm", 56.125, "outerDiameterMm", 72,
                        "jewelryWeightG", 48.2));
    }
    @Test void adminCreatesReadsReplacesClearsThenPublishesCustomerSafeDetails() throws Exception {
        var admin = admin();
        var draft = createProduct(admin, product("GEM", "gem"));
        String url = "/api/v1/admin/products/" + draft.get("id").asText() + "/gemology";
        var empty = admin.json(admin.getPath(url));
        assertThat(empty.get("gemology").isNull()).isTrue();
        assertThat(empty.get("jewelry").isNull()).isTrue();
        assertThat(admin.putJson(url, attributes()).getStatus()).isEqualTo(200);
        var stored = admin.json(admin.getPath(url));
        assertThat(stored.at("/gemology/species").asText()).isEqualTo("jadeite");
        assertThat(stored.at("/jewelry/innerDiameterMm").decimalValue()).isEqualByComparingTo("56.125");
        assertThat(stored.at("/gemology/comments").asText()).isEqualTo("Admin context");
        error(browser().getPath("/api/v1/products/gem"), 404, "PRODUCT_NOT_FOUND");
        assertThat(admin.putJson(url, Map.of("jewelry", Map.of("jewelryType", "NECKLACE", "necklaceLengthMm", 450))).getStatus()).isEqualTo(200);
        var replaced = admin.json(admin.getPath(url));
        assertThat(replaced.get("gemology").isNull()).isTrue();
        assertThat(replaced.at("/jewelry/innerDiameterMm").isNull()).isTrue();
        assertThat(admin.putJson(url, attributes()).getStatus()).isEqualTo(200);
        publish(admin, draft);
        for (String locale : List.of("vi", "en")) {
            var response = browser().getPath("/api/v1/products/gem?locale=" + locale);
            assertThat(response.getStatus()).isEqualTo(200);
            var detail = admin.json(response);
            assertThat(detail.at("/price/currency").asText()).isEqualTo("VND");
            assertThat(detail.at("/price/amount").asInt()).isEqualTo(12500000);
            assertThat(detail.at("/gemology/jadeTreatmentClassification").asText()).isEqualTo("A");
            assertThat(detail.at("/gemology/origin").isNull()).isTrue();
            assertThat(detail.get("gemology").has("comments")).isFalse();
            assertThat(detail.get("gemology").has("additionalAttributes")).isFalse();
            assertThat(detail.get("jewelry").has("additionalAttributes")).isFalse();
            assertThat(detail.get("gemology").has("productId")).isFalse();
        }
        error(admin.putJson(url, Map.of()), 409, "INVALID_PRODUCT_STATE");
        assertThat(admin.postJson("/api/v1/admin/products/" + draft.get("id").asText() + "/archive", Map.of()).getStatus()).isEqualTo(200);
        error(browser().getPath("/api/v1/products/gem"), 404, "PRODUCT_NOT_FOUND");
        error(admin.putJson(url, Map.of()), 409, "INVALID_PRODUCT_STATE");
        assertThat(admin.getPath(url).getStatus()).isEqualTo(200);
    }
    @Test void reusesSessionRolesCsrfAndSafeMissingProductErrors() throws Exception {
        var admin = admin();
        var draft = createProduct(admin, product("SECURITY", "security"));
        String url = "/api/v1/admin/products/" + draft.get("id").asText() + "/gemology";
        error(browser().getPath(url), 401, "AUTHENTICATION_REQUIRED");
        error(browser().putJson(url, attributes()), 401, "AUTHENTICATION_REQUIRED");
        verifiedCustomer("gem-user@example.com");
        var user = loggedIn("gem-user@example.com");
        error(user.getPath(url), 403, "ACCESS_DENIED");
        error(user.putJson(url, attributes()), 403, "ACCESS_DENIED");
        error(admin.send(put(url).contentType("application/json").content("{}")), 403, "ACCESS_DENIED");
        error(admin.send(put(url).header("X-CSRF-TOKEN", "invalid").contentType("application/json").content("{}")), 403, "ACCESS_DENIED");
        String missing = "/api/v1/admin/products/" + UUID.randomUUID() + "/gemology";
        error(admin.getPath(missing), 404, "PRODUCT_NOT_FOUND");
        error(admin.putJson(missing, attributes()), 404, "PRODUCT_NOT_FOUND");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM gemological_profiles", Integer.class)).isZero();
    }
    @Test void rejectsBadRequestsWithStableEnvelopesAndKeepsOldValues() throws Exception {
        var admin = admin();
        String id = createProduct(admin, product("INVALID", "invalid")).get("id").asText();
        String url = "/api/v1/admin/products/" + id + "/gemology";
        assertThat(admin.putJson(url, attributes()).getStatus()).isEqualTo(200);
        for (var invalid : List.of(
                Map.of("jewelry", Map.of("jewelryType", "BANGLE", "widthMm", 0)),
                Map.of("gemology", Map.of("species", "ruby", "jadeTreatmentClassification", "A")),
                Map.of("gemology", Map.of("species", "jadeite", "jadeTreatmentClassification", "D")),
                Map.of("gemology", Map.of("additionalAttributes", Map.of("credential", "value"))))) {
            error(admin.putJson(url, invalid), 400, "GEMOLOGY_VALIDATION_FAILED");
        }
        for (var invalid : List.of(Map.of("jewelry", Map.of("jewelryType", "UNKNOWN")),
                Map.of("jewelry", Map.of("jewelryType", "BANGLE", "widthMm", "about 5 cm")),
                Map.of("jewelry", Map.of("jewelryType", "BEAD_BRACELET", "beadCount", 1.5)))) {
            error(admin.putJson(url, invalid), 400, "BAD_REQUEST");
        }
        var csrf = admin.json(admin.getPath("/api/v1/auth/csrf"));
        error(admin.send(put(url).header(csrf.get("headerName").asText(), csrf.get("token").asText())
                .contentType("application/json").content("{")), 400, "BAD_REQUEST");
        assertThat(admin.json(admin.getPath(url)).at("/jewelry/innerDiameterMm").decimalValue()).isEqualByComparingTo("56.125");
    }
    @Test void existingProductsRemainPublishableWithoutAttributes() throws Exception {
        var admin = admin();
        var draft = createProduct(admin, product("PLAIN", "plain"));
        publish(admin, draft);
        var detail = browser().json(browser().getPath("/api/v1/products/plain"));
        assertThat(detail.get("gemology").isNull()).isTrue();
        assertThat(detail.get("jewelry").isNull()).isTrue();
        var list = browser().json(browser().getPath("/api/v1/products"));
        assertThat(list.get("items")).hasSize(1);
        assertThat(list.get("items").get(0).has("gemology")).isFalse();
    }
}
