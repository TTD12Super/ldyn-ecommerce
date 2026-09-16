package com.ldyn.identity.application;

import com.ldyn.identity.domain.Role;
import com.ldyn.identity.domain.UserStatus;
import com.ldyn.identity.infrastructure.CustomerRepository;
import com.ldyn.identity.infrastructure.CustomerRepository.Customer;
import com.ldyn.identity.infrastructure.RoleRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class RoleServiceTest {
    private final RoleRepository roles = mock(RoleRepository.class);
    private final CustomerRepository customers = mock(CustomerRepository.class);
    private final UUID actor = UUID.randomUUID(), target = UUID.randomUUID();
    private final Instant now = Instant.parse("2026-09-16T00:00:00Z");
    private final RoleService service = new RoleService(roles, customers, Clock.fixed(now, ZoneOffset.UTC));
    @BeforeEach void setup() {
        when(roles.isEffectiveAdmin(actor)).thenReturn(true);
        when(customers.findById(target)).thenReturn(Optional.of(new Customer(target, "user@example.com", true, UserStatus.ACTIVE, now)));
        when(roles.roles(target)).thenReturn(List.of(Role.USER));
    }
    @Test void assignsAndAuditsAfterSerializingAndCheckingActor() {
        service.change(actor, target, "ADMIN", true, "request-id");
        var order = inOrder(roles);
        order.verify(roles).lockMutations();
        order.verify(roles).isEffectiveAdmin(actor);
        order.verify(roles).roles(target);
        order.verify(roles).assign(target, Role.ADMIN, actor, now);
        order.verify(roles).audit(actor, target, Role.ADMIN, "ROLE_ASSIGNED", now, "request-id");
    }
    @Test void duplicateAssignmentAndAbsentRemovalDoNotWriteOrAudit() {
        service.change(actor, target, "USER", true, "id");
        service.change(actor, target, "ADMIN", false, "id");
        verify(roles, never()).assign(any(), any(), any(), any());
        verify(roles, never()).revoke(any(), any());
        verify(roles, never()).audit(any(), any(), any(), any(), any(), any());
    }
    @Test void rejectsUserAndUnknownRoles() {
        when(roles.isEffectiveAdmin(actor)).thenReturn(false);
        assertThatThrownBy(() -> service.change(actor, target, "ADMIN", true, "id"))
                .isInstanceOfSatisfying(AuthFailure.class, e -> assertThat(e.code()).isEqualTo("ACCESS_DENIED"));
        when(roles.isEffectiveAdmin(actor)).thenReturn(true);
        assertThatThrownBy(() -> service.change(actor, target, "SUPER_ADMIN", true, "id"))
                .isInstanceOfSatisfying(AuthFailure.class, e -> assertThat(e.code()).isEqualTo("ROLE_NOT_FOUND"));
        assertThat(Role.USER.authority().getAuthority()).isEqualTo("ROLE_USER");
        assertThat(Role.ADMIN.authority().getAuthority()).isEqualTo("ROLE_ADMIN");
    }
    @Test void protectsLastEffectiveAdmin() {
        when(roles.roles(target)).thenReturn(List.of(Role.ADMIN));
        when(roles.isEffectiveAdmin(target)).thenReturn(true);
        when(roles.effectiveAdmins()).thenReturn(1);
        assertThatThrownBy(() -> service.change(actor, target, "ADMIN", false, "id"))
                .isInstanceOfSatisfying(AuthFailure.class, e -> assertThat(e.code()).isEqualTo("LAST_ADMIN_REQUIRED"));
        verify(roles, never()).revoke(any(), any());
    }
    @Test void safeRevocationCreatesAudit() {
        when(roles.roles(target)).thenReturn(List.of(Role.ADMIN));
        when(roles.isEffectiveAdmin(target)).thenReturn(true);
        when(roles.effectiveAdmins()).thenReturn(2);
        service.change(actor, target, "ADMIN", false, "id");
        verify(roles).revoke(target, Role.ADMIN);
        verify(roles).audit(actor, target, Role.ADMIN, "ROLE_REVOKED", now, "id");
    }
    @Test void bootstrapRequiresVerifiedActiveAccountAndCannotAddSecondAdmin() {
        when(customers.findById(target)).thenReturn(Optional.of(new Customer(target, "user@example.com", false, UserStatus.ACTIVE, now)));
        assertThatThrownBy(() -> service.bootstrap(target, "id")).isInstanceOf(AuthFailure.class);
        when(customers.findById(target)).thenReturn(Optional.of(new Customer(target, "user@example.com", true, UserStatus.ACTIVE, now)));
        when(roles.effectiveAdmins()).thenReturn(1);
        assertThatThrownBy(() -> service.bootstrap(target, "id"))
                .isInstanceOfSatisfying(AuthFailure.class, e -> assertThat(e.code()).isEqualTo("ADMIN_ALREADY_EXISTS"));
        when(roles.effectiveAdmins()).thenReturn(0);
        service.bootstrap(target, "id");
        verify(roles).audit(null, target, Role.ADMIN, "ADMIN_BOOTSTRAPPED", now, "id");
    }
}
