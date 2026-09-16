package com.ldyn.identity.application;

import com.ldyn.identity.domain.Role;
import com.ldyn.identity.domain.UserStatus;
import com.ldyn.identity.infrastructure.CustomerRepository;
import com.ldyn.identity.infrastructure.CustomerRepository.Customer;
import com.ldyn.identity.infrastructure.RoleRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoleService {
    private final RoleRepository roles;
    private final CustomerRepository customers;
    private final Clock clock;
    public RoleService(RoleRepository roles, CustomerRepository customers, Clock clock) {
        this.roles = roles; this.customers = customers; this.clock = clock;
    }
    @Transactional(readOnly = true)
    public List<Role> inspect(UUID actor, UUID target) {
        requireAdmin(actor);
        requireCustomer(target);
        return roles.roles(target);
    }
    @Transactional
    public void change(UUID actor, UUID target, String code, boolean assign, String requestId) {
        roles.lockMutations();
        // Recheck after locking: a request admitted earlier may have lost ADMIN while waiting.
        requireAdmin(actor);
        Role role;
        try { role = Role.valueOf(code); }
        catch (IllegalArgumentException | NullPointerException exception) {
            throw new AuthFailure(404, "ROLE_NOT_FOUND", "Role was not found");
        }
        Customer customer = requireCustomer(target);
        boolean present = roles.roles(target).contains(role);
        if (present == assign) return; // Idempotent no-op; no fictitious change event.
        if (assign && role == Role.ADMIN) requireEligible(customer);
        if (!assign && role == Role.ADMIN && roles.isEffectiveAdmin(target) && roles.effectiveAdmins() <= 1) {
            throw new AuthFailure(409, "LAST_ADMIN_REQUIRED", "At least one active verified administrator must remain");
        }
        if (assign) roles.assign(target, role, actor, clock.instant());
        else roles.revoke(target, role);
        roles.audit(actor, target, role, assign ? "ROLE_ASSIGNED" : "ROLE_REVOKED", clock.instant(), requestId);
    }
    /** Only the opt-in startup runner calls this; there is no HTTP bootstrap endpoint. */
    @Transactional
    public void bootstrap(UUID target, String requestId) {
        roles.lockMutations();
        Customer customer = requireCustomer(target);
        requireEligible(customer);
        if (roles.isEffectiveAdmin(target)) return;
        if (roles.effectiveAdmins() != 0) {
            throw new AuthFailure(409, "ADMIN_ALREADY_EXISTS", "Use an existing administrator to assign roles");
        }
        roles.assign(target, Role.ADMIN, null, clock.instant());
        roles.audit(null, target, Role.ADMIN, "ADMIN_BOOTSTRAPPED", clock.instant(), requestId);
    }
    private void requireAdmin(UUID actor) {
        if (!roles.isEffectiveAdmin(actor)) throw new AuthFailure(403, "ACCESS_DENIED", "Access is denied");
    }
    private Customer requireCustomer(UUID id) {
        return customers.findById(id).orElseThrow(() -> new AuthFailure(404, "USER_NOT_FOUND", "User was not found"));
    }
    private void requireEligible(Customer customer) {
        if (!customer.emailVerified() || customer.status() != UserStatus.ACTIVE) {
            throw new AuthFailure(409, "ADMIN_ACCOUNT_INELIGIBLE", "Administrator must be active and email verified");
        }
    }
}
