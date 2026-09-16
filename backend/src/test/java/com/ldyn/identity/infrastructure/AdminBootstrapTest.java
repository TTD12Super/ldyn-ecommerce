package com.ldyn.identity.infrastructure;

import com.ldyn.identity.application.RoleService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminBootstrapTest {
    private final RoleService roles = mock(RoleService.class);
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(AdminBootstrap.class).withBean(RoleService.class, () -> roles);

    @Test void disabledByDefaultAndExplicitFalse() {
        runner.run(context -> assertThat(context).doesNotHaveBean(AdminBootstrap.class));
        runner.withPropertyValues("ldyn.admin-bootstrap.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(AdminBootstrap.class));
        verifyNoInteractions(roles);
    }
    @Test void requiresExplicitUuidAndDelegatesOnlyWhenEnabled() {
        runner.withPropertyValues("ldyn.admin-bootstrap.enabled=true")
                .run(context -> assertThat(context).hasFailed());
        runner.withPropertyValues("ldyn.admin-bootstrap.enabled=true", "ldyn.admin-bootstrap.user-id=invalid")
                .run(context -> assertThat(context).hasFailed());
        UUID id = UUID.randomUUID();
        runner.withPropertyValues("ldyn.admin-bootstrap.enabled=true", "ldyn.admin-bootstrap.user-id=" + id)
                .run(context -> {
                    assertThat(context).hasSingleBean(AdminBootstrap.class);
                    context.getBean(AdminBootstrap.class).run(new DefaultApplicationArguments());
                });
        verify(roles).bootstrap(eq(id), startsWith("bootstrap-"));
    }
}
