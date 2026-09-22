package com.ldyn.checkout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.ldyn.catalog.support.CatalogPostgresSupport;
import com.ldyn.identity.support.MockBrowser;
import com.ldyn.inventory.application.InventoryService;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class CheckoutContractIT extends CatalogPostgresSupport {
    @Autowired InventoryService inventory;

    @Test
    void createsImmutableAddressAndReadyCheckoutWithIdempotentRetry() throws Exception {
        var admin = admin();
        var product = publish(admin, createProduct(admin, product("CHECKOUT", "checkout-product")));
        UUID productId = UUID.fromString(product.get("id").asText());
        inventory.initialize(productId, 1);

        verifiedCustomer("checkout-user@example.com");
        MockBrowser user = loggedIn("checkout-user@example.com");
        assertThat(user.postJson("/api/v1/cart/items", Map.of("productId", productId, "quantity", 1)).getStatus()).isEqualTo(200);
        var addressResponse = user.postJson("/api/v1/addresses", Map.of(
                "recipientName", "  Nguyen   Van A ", "phone", "0901 234-567", "provinceCode", "01", "provinceName", "Ha Noi",
                "wardCode", "00001", "wardName", "Ba Dinh", "addressLine", "1 Ly Thuong Kiet", "isDefault", true));
        assertThat(addressResponse.getStatus()).isEqualTo(201);
        JsonNode address = user.json(addressResponse);
        assertThat(address.get("phone").asText()).isEqualTo("+84901234567");
        UUID addressId = UUID.fromString(address.get("id").asText());

        var checkoutResponse = user.postJson("/api/v1/checkout?locale=vi", Map.of("addressId", addressId), Map.of("Idempotency-Key", "checkout-key-1"));
        assertThat(checkoutResponse.getStatus()).isEqualTo(200);
        JsonNode checkout = user.json(checkoutResponse);
        assertThat(checkout.get("status").asText()).isEqualTo("READY");
        assertThat(checkout.get("shippingFee").get("amount").asInt()).isZero();
        assertThat(checkout.get("items")).hasSize(1);

        var retry = user.postJson("/api/v1/checkout?locale=vi", Map.of("addressId", addressId), Map.of("Idempotency-Key", "checkout-key-1"));
        assertThat(retry.getStatus()).isEqualTo(200);
        assertThat(user.json(retry).get("id").asText()).isEqualTo(checkout.get("id").asText());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM inventory_reservations WHERE checkout_id=? AND status='ACTIVE'", Integer.class, UUID.fromString(checkout.get("id").asText()))).isEqualTo(1);
        assertThat(user.json(user.getPath("/api/v1/cart")).get("items")).hasSize(1);
    }
}
