package com.ldyn.identity.web;

import com.ldyn.identity.application.AuthenticationService;
import com.ldyn.identity.domain.CustomerPrincipal;
import com.ldyn.identity.web.dto.CustomerResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CustomerController {
    private final AuthenticationService service;
    public CustomerController(AuthenticationService service) { this.service = service; }
    @GetMapping("/api/v1/users/me")
    public CustomerResponse me(@AuthenticationPrincipal CustomerPrincipal principal) {
        return CustomerResponse.from(service.profile(principal));
    }
}
