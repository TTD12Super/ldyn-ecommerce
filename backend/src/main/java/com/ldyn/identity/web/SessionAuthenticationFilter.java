package com.ldyn.identity.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ldyn.common.error.ApiError;
import com.ldyn.common.web.RequestIdFilter;
import com.ldyn.identity.application.AuthenticationService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import com.ldyn.identity.infrastructure.RoleRepository;
import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** A new security context per request, established only by an active database session. */
public class SessionAuthenticationFilter extends OncePerRequestFilter {
    private final AuthenticationService service;
    private final AuthCookies cookies;
    private final ObjectMapper mapper;
    private final RoleRepository roles;
    public SessionAuthenticationFilter(AuthenticationService service, AuthCookies cookies, ObjectMapper mapper, RoleRepository roles) {
        this.service = service; this.cookies = cookies; this.mapper = mapper; this.roles = roles;
    }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            service.authenticate(cookies.read(request)).ifPresent(principal -> {
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null,
                        roles.roles(principal.userId()).stream().map(com.ldyn.identity.domain.Role::authority).toList()));
                SecurityContextHolder.setContext(context);
            });
        } catch (DataAccessException exception) {
            response.setStatus(503);
            response.setContentType("application/json");
            mapper.writeValue(response.getOutputStream(), ApiError.of("SERVICE_UNAVAILABLE",
                    "Service is temporarily unavailable", RequestIdFilter.getRequestId(request)));
            return;
        }
        chain.doFilter(request, response);
    }
}
