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
class BootstrapIT {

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
                .singleElement()
                .satisfies(info -> {
                    assertThat(info.getVersion().getVersion()).isEqualTo("1");
                    assertThat(info.getDescription()).isEqualTo("initial identity");
                });

        // Only Flyway's technical history and the Task 004 identity foundation may exist.
        try (Connection connection = dataSource.getConnection();
             var tables = connection.getMetaData().getTables(null, "PUBLIC", "%", new String[]{"TABLE"})) {
            List<String> tableNames = new ArrayList<>();
            while (tables.next()) {
                tableNames.add(tables.getString("TABLE_NAME").toLowerCase());
            }
            assertThat(tableNames).containsExactlyInAnyOrder("flyway_schema_history", "users");
        }
    }

    @Test
    void doesNotCreateDefaultUsersOrEnableDatabaseInitialization() {
        assertThat(context.getBeansOfType(UserDetailsService.class)).isEmpty();
        assertThat(environment.getProperty("spring.sql.init.mode")).isEqualTo("never");
        assertThat(environment.getProperty("spring.jpa.open-in-view", Boolean.class)).isFalse();
        assertThat(context.getBean(RequestMappingHandlerMapping.class).getHandlerMethods().keySet())
                .allSatisfy(mapping -> assertThat(mapping.getPatternValues())
                        .noneMatch(pattern -> pattern.startsWith("/__test/")));
    }
}
