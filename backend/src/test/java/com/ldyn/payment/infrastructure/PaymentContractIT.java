package com.ldyn.payment.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import com.fasterxml.jackson.databind.JsonNode;
import com.ldyn.catalog.support.CatalogPostgresSupport;
import com.ldyn.identity.support.MockBrowser;
import com.ldyn.inventory.application.InventoryService;
import com.ldyn.shipping.application.ShippingService;
import com.ldyn.notification.application.NotificationService;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "ldyn.payment.provider=simulated")
class PaymentContractIT extends CatalogPostgresSupport {
    @Autowired InventoryService inventory;
    @Autowired ShippingService shipping;
    @Autowired NotificationService notifications;
    @Test void idempotentPaymentAndVerifiedWebhookFinalizeReservationOnce() throws Exception {
        var admin = admin(); var product = publish(admin, createProduct(admin, product("PAY", "payment-product"))); UUID productId = UUID.fromString(product.get("id").asText()); inventory.initialize(productId, 1);
        verifiedCustomer("payment-user@example.com"); MockBrowser user = loggedIn("payment-user@example.com");
        assertThat(user.postJson("/api/v1/cart/items", Map.of("productId", productId, "quantity", 1)).getStatus()).isEqualTo(200);
        var address = user.postJson("/api/v1/addresses", Map.of("recipientName", "Nguyen Van B", "phone", "0901234567", "provinceCode", "01", "provinceName", "Ha Noi", "wardCode", "00001", "wardName", "Ba Dinh", "addressLine", "1 Ly Thuong Kiet", "isDefault", true));
        UUID addressId = UUID.fromString(user.json(address).get("id").asText());
        var checkout = user.json(user.postJson("/api/v1/checkout?locale=vi", Map.of("addressId", addressId), Map.of("Idempotency-Key", "checkout-pay-1")));
        String checkoutId = checkout.get("id").asText();
        var created = user.postJson("/api/v1/payments", Map.of("checkoutId", checkoutId), Map.of("Idempotency-Key", "payment-key-1"));
        assertThat(created.getStatus()).isEqualTo(201); JsonNode payment = user.json(created); assertThat(payment.get("status").asText()).isEqualTo("PENDING");
        assertThat(user.json(user.postJson("/api/v1/payments", Map.of("checkoutId", checkoutId), Map.of("Idempotency-Key", "payment-key-1"))).get("id").asText()).isEqualTo(payment.get("id").asText());
        String merchant = jdbc.queryForObject("SELECT merchant_reference FROM payment_intents WHERE id=?", String.class, UUID.fromString(payment.get("id").asText()));
        String providerRef = payment.get("providerReference").asText(); String raw = "{\"eventId\":\"event-1\",\"merchantReference\":\"" + merchant + "\",\"providerReference\":\"" + providerRef + "\",\"amount\":" + payment.get("amount").get("amount").asText() + ",\"currency\":\"VND\",\"status\":\"PAID\"}";
        var webhook = user.send(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/payments/webhook").header("X-Payment-Provider", "simulated").header("X-Payment-Signature", "bad").contentType("application/json").content(raw)); assertThat(webhook.getStatus()).isEqualTo(401);
        var signed = user.send(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/payments/webhook").header("X-Payment-Provider", "simulated").header("X-Payment-Signature", SimulatedPaymentProvider.signatureFor("local-only-payment-secret", raw)).contentType("application/json").content(raw));
        assertThat(signed.getStatus()).isEqualTo(204); assertThat(user.json(user.getPath("/api/v1/payments/" + payment.get("id").asText())).get("status").asText()).isEqualTo("PAID");
        assertThat(jdbc.queryForObject("SELECT sold_quantity FROM inventory_items WHERE product_id=?", Integer.class, productId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events WHERE event_type='PaymentCompleted'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events WHERE event_type='OrderCreated'", Integer.class)).isEqualTo(1);
        var orders = user.getPath("/api/v1/orders");
        assertThat(orders.getStatus()).isEqualTo(200);
        JsonNode order = user.json(orders).get(0);
        assertThat(order.get("status").asText()).isEqualTo("CONFIRMED");
        assertThat(notifications.processPending()).isGreaterThanOrEqualTo(1);
        assertThat(notifications.list()).anyMatch(value -> value.notificationType().equals("ORDER_CONFIRMED") && value.status().equals("SENT"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orders WHERE payment_id=?", Integer.class, UUID.fromString(payment.get("id").asText()))).isEqualTo(1);
        assertThat(user.getPath("/api/v1/orders/" + order.get("id").asText()).getStatus()).isEqualTo(200);
        verifiedCustomer("payment-other@example.com");
        MockBrowser other = loggedIn("payment-other@example.com");
        assertThat(other.getPath("/api/v1/orders/" + order.get("id").asText()).getStatus()).isEqualTo(404);
        assertThat(admin.getPath("/api/v1/admin/orders").getStatus()).isEqualTo(200);
        assertThat(admin.postJson("/api/v1/admin/orders/" + order.get("id").asText() + "/status", Map.of("status", "PREPARING", "reason", "Inventory is being prepared")).getStatus()).isEqualTo(200);
        assertThat(admin.postJson("/api/v1/admin/orders/" + order.get("id").asText() + "/status", Map.of("status", "READY_TO_SHIP")).getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM shipments WHERE order_id=?", Integer.class, UUID.fromString(order.get("id").asText()))).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events WHERE event_type='ShipmentRequested'", Integer.class)).isEqualTo(1);
        assertThat(admin.getPath("/api/v1/admin/orders/" + order.get("id").asText() + "/shipment").getStatus()).isEqualTo(200);
        assertThat(shipping.processPending()).isEqualTo(1);
        var shipment = user.json(user.getPath("/api/v1/orders/" + order.get("id").asText() + "/shipment"));
        assertThat(shipment.get("status").asText()).isEqualTo("CREATED");
        assertThat(shipment.get("trackingNumber").asText()).startsWith("SPXVN");
        assertThat(other.getPath("/api/v1/orders/" + order.get("id").asText() + "/shipment").getStatus()).isEqualTo(404);
        assertThat(admin.postJson("/api/v1/admin/orders/" + order.get("id").asText() + "/shipment/refresh", Map.of()).getStatus()).isEqualTo(200);
        assertThat(admin.postJson("/api/v1/admin/orders/" + order.get("id").asText() + "/status", Map.of("status", "CONFIRMED")).getStatus()).isEqualTo(409);
        assertThat(user.send(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/payments/webhook").header("X-Payment-Provider", "simulated").header("X-Payment-Signature", SimulatedPaymentProvider.signatureFor("local-only-payment-secret", raw)).contentType("application/json").content(raw)).getStatus()).isEqualTo(204);
        assertThat(jdbc.queryForObject("SELECT sold_quantity FROM inventory_items WHERE product_id=?", Integer.class, productId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orders WHERE payment_id=?", Integer.class, UUID.fromString(payment.get("id").asText()))).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events WHERE event_type='OrderCreated'", Integer.class)).isEqualTo(1);
    }
}
