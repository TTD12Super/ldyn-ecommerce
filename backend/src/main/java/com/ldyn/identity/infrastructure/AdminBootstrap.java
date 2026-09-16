package com.ldyn.identity.infrastructure;

import com.ldyn.identity.application.RoleService;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Operator-only opt-in; disabled unless explicitly enabled for controlled setup. */
@Component
@ConditionalOnProperty(name = "ldyn.admin-bootstrap.enabled", havingValue = "true")
public class AdminBootstrap implements ApplicationRunner {
    private final RoleService roles;
    private final UUID userId;
    public AdminBootstrap(RoleService roles, @Value("${ldyn.admin-bootstrap.user-id}") UUID userId) {
        this.roles = roles; this.userId = userId;
    }
    @Override public void run(ApplicationArguments arguments) {
        roles.bootstrap(userId, "bootstrap-" + UUID.randomUUID());
    }
}
