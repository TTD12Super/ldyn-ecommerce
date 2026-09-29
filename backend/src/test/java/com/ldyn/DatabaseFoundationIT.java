package com.ldyn;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ldyn.identity.domain.User;
import jakarta.persistence.EntityManagerFactory;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
class DatabaseFoundationIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17.11-bookworm");

    @DynamicPropertySource
    static void configurePostgres(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @Autowired private ApplicationContext context;
    @Autowired private DataSource dataSource;
    @Autowired private EntityManagerFactory entityManagerFactory;
    @Autowired private Flyway flyway;

    private JdbcTemplate jdbcTemplate() {
        return new JdbcTemplate(dataSource);
    }

    @Test
    void migratesAnEmptyPostgresDatabaseAndValidatesTheJpaMapping() {
        JdbcTemplate jdbc = jdbcTemplate();

        assertThat(context.getBean(LdynApplication.class)).isNotNull();
        assertThat(entityManagerFactory.getMetamodel().getEntities())
                .extracting(entityType -> entityType.getJavaType().getName())
                .containsExactly(User.class.getName());

        List<String> tables = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables "
                        + "WHERE table_schema = 'public' ORDER BY table_name",
                String.class);
        assertThat(tables).containsExactly("admin_audit_events", "auth_challenges", "auth_sessions", "behavior_events", "cart_items", "carts", "categories", "category_translations",
                "certificate_attachments", "checkout_address_snapshots", "checkout_items", "checkouts", "collection_translations", "collections", "customer_addresses", "external_identities", "flyway_schema_history",
                "gemological_profiles", "inventory_items", "inventory_reservations", "jewelry_attributes", "knowledge_article_translations", "knowledge_articles", "notifications", "order_address_snapshots", "order_costs", "order_items", "order_status_history", "orders", "outbox_events", "payment_intents", "payment_webhook_receipts", "product_answers", "product_categories", "product_certificates",
                "product_collections", "product_discovery_attributes", "product_discovery_profiles", "product_media", "product_media_translations", "product_questions", "product_reviews", "product_translations", "products",
                "role_audit", "roles", "shipments", "stored_objects", "user_credentials", "user_roles", "users", "wishlists");

        List<Map<String, Object>> history = jdbc.queryForList(
                "SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank");
        assertThat(history).hasSize(20);
        assertThat(history.getFirst()).satisfies(row -> {
            assertThat(row.get("version").toString()).isEqualTo("1");
            assertThat(row.get("description")).isEqualTo("initial identity");
            assertThat(row.get("success")).isEqualTo(true);
        });
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
    }

    @Test
    void createsTheDocumentedUsersConstraintsAndIntentionalIndexes() {
        JdbcTemplate jdbc = jdbcTemplate();

        List<String> constraints = jdbc.queryForList(
                "SELECT constraint_name FROM information_schema.table_constraints "
                        + "WHERE table_schema = 'public' AND table_name = 'users' "
                        // PostgreSQL 17 exposes implementation-generated NOT NULL constraints here;
                        // this assertion is for the migration's intentional named constraints.
                        + "AND constraint_name NOT LIKE '%_not_null' "
                        + "ORDER BY constraint_name",
                String.class);
        assertThat(constraints).containsExactly(
                "ck_users_email_normalized", "ck_users_email_not_blank", "ck_users_status", "pk_users", "uk_users_email");

        List<String> indexes = jdbc.queryForList(
                "SELECT indexname FROM pg_indexes WHERE schemaname = 'public' AND tablename = 'users' "
                        + "ORDER BY indexname",
                String.class);
        assertThat(indexes).containsExactly("pk_users", "uk_users_email");
    }

    @Test
    void enforcesTheCriticalUniqueEmailInvariant() {
        JdbcTemplate jdbc = jdbcTemplate();
        Instant now = Instant.now();
        String email = "unique@example.com";
        jdbc.update(
                "INSERT INTO users (id, email, status, created_at, updated_at) VALUES (?, ?, ?, ?, ?)",
                UUID.randomUUID(), email, "ACTIVE", Timestamp.from(now), Timestamp.from(now));

        assertThatThrownBy(() -> jdbc.update(
                        "INSERT INTO users (id, email, status, created_at, updated_at) VALUES (?, ?, ?, ?, ?)",
                        UUID.randomUUID(), email, "ACTIVE", Timestamp.from(now), Timestamp.from(now)))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("uk_users_email");
    }
}
