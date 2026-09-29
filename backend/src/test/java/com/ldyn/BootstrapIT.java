package com.ldyn;

import jakarta.persistence.EntityManagerFactory;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BootstrapIT extends com.ldyn.support.PostgresBootstrapSupport {

    @Autowired private ApplicationContext context;
    @Autowired private Environment environment;
    @Autowired private EntityManagerFactory entityManagerFactory;
    @Autowired private Flyway flyway;
    @Autowired private DataSource dataSource;

    @Test
    void bootsWithFlywayAndJpaValidationForTheIdentityFoundation() throws Exception {
        assertThat(context.getBean(LdynApplication.class)).isNotNull();
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(entityManagerFactory.getProperties()).containsEntry("hibernate.hbm2ddl.auto", "validate");
        assertThat(entityManagerFactory.getMetamodel().getEntities())
                .extracting(entityType -> entityType.getName())
                .containsExactly("User");
        assertThat(flyway.getConfiguration().isCleanDisabled()).isTrue();
        assertThat(flyway.getConfiguration().isBaselineOnMigrate()).isFalse();
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
        assertThat(flyway.info().all())
                .filteredOn(info -> info.getVersion() != null)
                        .extracting(info -> info.getVersion().getVersion()).containsExactly("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19", "20");

        // The schema includes the completed checkout address foundation.
        try (Connection connection = dataSource.getConnection();
             var tables = connection.getMetaData().getTables(null, "public", "%", new String[]{"TABLE"})) {
            List<String> tableNames = new ArrayList<>();
            while (tables.next()) {
                tableNames.add(tables.getString("TABLE_NAME").toLowerCase());
            }
            assertThat(tableNames).containsExactlyInAnyOrder("flyway_schema_history", "users", "user_credentials",
                    "auth_sessions", "auth_challenges", "external_identities", "roles", "user_roles", "role_audit", "admin_audit_events",
                    "products", "product_translations", "categories", "category_translations",
                    "collections", "collection_translations", "product_categories", "product_collections",
                    "gemological_profiles", "jewelry_attributes", "product_discovery_profiles", "product_discovery_attributes", "product_certificates", "stored_objects",
                    "product_media", "product_media_translations", "certificate_attachments", "inventory_items", "inventory_reservations", "carts", "cart_items", "wishlists",
                    "customer_addresses", "checkouts", "checkout_items", "checkout_address_snapshots", "payment_intents", "payment_webhook_receipts", "outbox_events",
                    "notifications", "order_costs", "orders", "order_items", "order_address_snapshots", "order_status_history", "product_answers", "product_questions", "product_reviews", "shipments", "knowledge_articles", "knowledge_article_translations", "behavior_events");
        }
    }

    @Test
    void doesNotCreateDefaultUsersOrEnableDatabaseInitialization() {
        assertThat(context.getBeansOfType(UserDetailsService.class)).isEmpty();
        assertThat(environment.getProperty("spring.sql.init.mode")).isEqualTo("never");
        assertThat(environment.getProperty("spring.jpa.open-in-view", Boolean.class)).isFalse();
        assertThat(context.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class).getHandlerMethods().keySet())
                .allSatisfy(mapping -> assertThat(mapping.getPatternValues())
                        .noneMatch(pattern -> pattern.startsWith("/__test/")));
    }
}
