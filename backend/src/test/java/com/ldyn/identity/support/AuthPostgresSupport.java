package com.ldyn.identity.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ldyn.identity.application.AuthenticationService;
import com.ldyn.identity.domain.ChallengePurpose;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "ldyn.auth.local-http=true", "ldyn.auth.allowed-origins=http://localhost:5173",
        "ldyn.auth.ip-limit=1000", "ldyn.auth.account-limit=100"})
@ActiveProfiles("test")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Import(AuthPostgresSupport.TestBeans.class)
public abstract class AuthPostgresSupport {
    // One real PostgreSQL instance per test JVM, cleaned by Testcontainers/Ryuk at JVM shutdown.
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17.11-bookworm");
    static { POSTGRES.start(); }
    @DynamicPropertySource static void postgres(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }
    @TestConfiguration(proxyBeanMethods = false)
    static class TestBeans {
        @Bean @Primary MutableClock testClock() { return new MutableClock(); }
        @Bean @Primary TestMailbox testMailbox() { return new TestMailbox(); }
    }
    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper mapper;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected MutableClock clock;
    @Autowired protected TestMailbox mailbox;
    @Autowired protected AuthenticationService service;
    protected static final String PASSWORD = "a customer passphrase1!";
    @BeforeEach void cleanAuthenticationState() {
        for (String table : new String[]{"admin_audit_events", "order_costs", "behavior_events", "knowledge_article_translations", "knowledge_articles", "product_answers", "product_questions", "product_reviews", "notifications", "outbox_events", "shipments", "order_status_history", "order_address_snapshots", "order_items", "orders", "payment_webhook_receipts", "payment_intents", "cart_items", "wishlists", "carts", "inventory_reservations", "inventory_items", "product_discovery_attributes", "product_discovery_profiles", "certificate_attachments", "product_media_translations", "product_media", "stored_objects", "product_certificates"}) {
            jdbc.update("DELETE FROM " + table);
        }
        for (String table : new String[]{"role_audit", "user_roles", "external_identities", "auth_challenges", "auth_sessions", "user_credentials", "users"}) {
            jdbc.update("DELETE FROM " + table);
        }
        mailbox.reset(); clock.reset();
    }
    protected void verifiedCustomer(String email) {
        service.register(email, PASSWORD);
        service.verifyEmail(mailbox.token(email, ChallengePurpose.VERIFY_EMAIL));
    }
    protected Map<String, String> loginBody(String email) { return Map.of("email", email, "password", PASSWORD); }
}
