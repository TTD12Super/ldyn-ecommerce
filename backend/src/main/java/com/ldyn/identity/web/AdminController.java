package com.ldyn.identity.web;

import com.ldyn.common.web.RequestIdFilter;
import com.ldyn.identity.application.AuthenticationService;
import com.ldyn.identity.application.RoleService;
import com.ldyn.identity.domain.CustomerPrincipal;
import com.ldyn.identity.web.dto.AdminResponse;
import com.ldyn.identity.web.dto.UserRolesResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final RoleService roles;
    private final AuthenticationService auth;
    public AdminController(RoleService roles, AuthenticationService auth) { this.roles = roles; this.auth = auth; }

    @GetMapping("/me")
    public AdminResponse me(@AuthenticationPrincipal CustomerPrincipal principal) {
        var memberships = roles.inspect(principal.userId(), principal.userId());
        var customer = auth.profile(principal);
        return new AdminResponse(customer.id(), customer.email(), memberships);
    }
    @GetMapping("/users/{userId}/roles")
    public UserRolesResponse inspect(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID userId) {
        return new UserRolesResponse(userId, roles.inspect(principal.userId(), userId));
    }
    @PostMapping("/users/{userId}/roles/{roleCode}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assign(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID userId,
            @PathVariable String roleCode, HttpServletRequest request) {
        roles.change(principal.userId(), userId, roleCode, true, RequestIdFilter.getRequestId(request));
    }
    @DeleteMapping("/users/{userId}/roles/{roleCode}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID userId,
            @PathVariable String roleCode, HttpServletRequest request) {
        roles.change(principal.userId(), userId, roleCode, false, RequestIdFilter.getRequestId(request));
    }
}
