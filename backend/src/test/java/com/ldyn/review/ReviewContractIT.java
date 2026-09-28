package com.ldyn.review;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.ldyn.catalog.support.CatalogPostgresSupport;
import com.ldyn.identity.support.MockBrowser;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReviewContractIT extends CatalogPostgresSupport {
    @Test
    void onlyVerifiedPurchasersCanReviewAndModeratedContentBecomesPublic() throws Exception {
        var admin = admin();
        var product = publish(admin, createProduct(admin, product("REVIEW-1", "review-product")));
        UUID productId = UUID.fromString(product.get("id").asText());
        verifiedCustomer("reviewer@example.com");
        verifiedCustomer("nonbuyer@example.com");
        UUID customer = userId("reviewer@example.com");
        UUID order = seedPaidOrder(customer, productId, "REVIEW-1", "review-product");

        MockBrowser reviewer = loggedIn("reviewer@example.com");
        var created = reviewer.postJson("/api/v1/products/review-product/reviews", Map.of(
                "orderId", order, "rating", 5, "title", "Beautiful", "body", "The stone is lovely."));
        assertThat(created.getStatus()).isEqualTo(200);
        UUID review = UUID.fromString(reviewer.json(created).get("id").asText());
        assertThat(reviewer.json(reviewer.getPath("/api/v1/products/review-product/reviews"))).isEmpty();
        assertThat(reviewer.postJson("/api/v1/products/review-product/reviews", Map.of(
                "orderId", order, "rating", 5, "body", "Duplicate")).getStatus()).isEqualTo(409);

        MockBrowser outsider = loggedIn("nonbuyer@example.com");
        assertThat(outsider.postJson("/api/v1/products/review-product/reviews", Map.of(
                "orderId", order, "rating", 4, "body", "Not eligible")).getStatus()).isEqualTo(403);

        assertThat(admin.postJson("/api/v1/admin/reviews/" + review + "/moderate", Map.of("status", "PUBLISHED")).getStatus()).isEqualTo(200);
        JsonNode publicReviews = reviewer.json(reviewer.getPath("/api/v1/products/review-product/reviews"));
        assertThat(publicReviews).hasSize(1);
        assertThat(publicReviews.get(0).get("body").asText()).isEqualTo("The stone is lovely.");
    }

    @Test
    void questionsRemainPrivateUntilModeratedAndCanReceiveAnAnswer() throws Exception {
        var admin = admin();
        publish(admin, createProduct(admin, product("QA-1", "qa-product")));
        verifiedCustomer("questioner@example.com");
        MockBrowser customer = loggedIn("questioner@example.com");
        var created = customer.postJson("/api/v1/products/qa-product/questions", Map.of("body", "Is this natural jade?"));
        assertThat(created.getStatus()).isEqualTo(200);
        UUID question = UUID.fromString(customer.json(created).get("id").asText());
        assertThat(customer.json(customer.getPath("/api/v1/products/qa-product/questions"))).isEmpty();
        assertThat(admin.postJson("/api/v1/admin/questions/" + question + "/moderate", Map.of("status", "PUBLISHED")).getStatus()).isEqualTo(200);
        assertThat(admin.postJson("/api/v1/admin/questions/" + question + "/answer", Map.of("body", "The listing includes the reported material details.")).getStatus()).isEqualTo(200);
        JsonNode questions = customer.json(customer.getPath("/api/v1/products/qa-product/questions"));
        assertThat(questions).hasSize(1);
        assertThat(questions.get(0).get("answers")).hasSize(1);
    }

    private UUID userId(String email) {
        return jdbc.queryForObject("SELECT id FROM users WHERE email=?", UUID.class, email);
    }

    private UUID seedPaidOrder(UUID customer, UUID product, String sku, String slug) {
        UUID checkout = UUID.randomUUID();
        UUID payment = UUID.randomUUID();
        UUID order = UUID.randomUUID();
        Timestamp now = Timestamp.from(Instant.now());
        jdbc.update("INSERT INTO checkouts(id,customer_id,status,subtotal,shipping_fee,total,currency,reservation_expires_at,idempotency_key,created_at,updated_at) VALUES(?,?, 'READY',12500000,0,12500000,'VND',?,?,?,?)",
                checkout, customer, Timestamp.from(now.toInstant().plusSeconds(600)), "review-checkout-" + order, now, now);
        jdbc.update("INSERT INTO payment_intents(id,checkout_id,customer_id,provider,merchant_reference,amount,currency,status,idempotency_key,redirect_url,expires_at,created_at,updated_at,paid_at) VALUES(?,?,?,?,?,?,'VND','PAID',?,?,?, ?,?,?)",
                payment, checkout, customer, "TEST", "review-payment-" + order, 12500000, "review-payment-key-" + order, "http://localhost/test", Timestamp.from(now.toInstant().plusSeconds(600)), now, now, now);
        jdbc.update("INSERT INTO orders(id,order_number,customer_id,checkout_id,payment_id,payment_provider,payment_reference,status,subtotal,shipping_fee,total,currency,created_at,updated_at,confirmed_at) VALUES(?,?,?,?,?,?,?,'CONFIRMED',12500000,0,12500000,'VND',?,?,?)",
                order, "LDYN-REVIEW-" + order.toString().substring(0, 8), customer, checkout, payment, "TEST", "review-payment-" + order, now, now, now);
        jdbc.update("INSERT INTO order_items(id,order_id,product_id,quantity,sku,name,slug,unit_price,line_total,currency) VALUES(?,?,?,?,?,?,?,12500000,12500000,'VND')",
                UUID.randomUUID(), order, product, 1, sku, "Jade review product", slug);
        return order;
    }
}
