package com.ldyn.identity.infrastructure;

import java.io.IOException;
import java.util.List;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ldyn.common.error.ApiError;
import com.ldyn.common.web.RequestIdFilter;
import com.ldyn.identity.application.AuthenticationService;
import com.ldyn.identity.web.AuthCookies;
import com.ldyn.identity.web.SessionAuthenticationFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.DefaultCorsProcessor;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration(proxyBeanMethods = false)
public class SecurityConfiguration {
    private final ObjectMapper mapper;
    public SecurityConfiguration(ObjectMapper mapper) { this.mapper = mapper; }

    @Bean CsrfTokenRepository csrfTokenRepository(AuthProperties properties) {
        var csrf = new CookieCsrfTokenRepository();
        csrf.setCookieName(properties.csrfCookieName());
        csrf.setHeaderName("X-CSRF-TOKEN");
        csrf.setCookieCustomizer(cookie -> cookie.httpOnly(true).secure(!properties.localHttp())
                .sameSite("Lax").path("/"));
        return csrf;
    }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http, AuthenticationService service,
            AuthCookies cookies, AuthProperties properties, CsrfTokenRepository csrf, RoleRepository roles) throws Exception {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(properties.allowedOrigins());
        cors.setAllowCredentials(true);
        cors.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Content-Type", "X-CSRF-TOKEN", "X-Request-ID", "Idempotency-Key", "X-Payment-Provider", "X-Payment-Signature"));
        cors.setExposedHeaders(List.of("X-Request-ID"));
        cors.setMaxAge(600L);
        var source = new UrlBasedCorsConfigurationSource();
        var adminCors = new CorsConfiguration(cors);
        adminCors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        source.registerCorsConfiguration("/api/v1/admin/**", adminCors);
        source.registerCorsConfiguration("/api/v1/cart/**", adminCors);
        source.registerCorsConfiguration("/api/v1/wishlist/**", adminCors);
        source.registerCorsConfiguration("/api/v1/addresses/**", adminCors);
        source.registerCorsConfiguration("/api/v1/checkout/**", adminCors);
        source.registerCorsConfiguration("/api/v1/payments/**", adminCors);
        source.registerCorsConfiguration("/**", cors);
        var corsFilter = new CorsFilter(source);
        corsFilter.setCorsProcessor((configuration, request, servletResponse) -> new DefaultCorsProcessor() {
            @Override protected void rejectRequest(ServerHttpResponse response) throws IOException {
                response.setStatusCode(HttpStatus.FORBIDDEN);
                response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
                mapper.writeValue(response.getBody(), ApiError.of("ACCESS_DENIED", "Access is denied",
                        RequestIdFilter.getRequestId(request)));
            }
        }.processRequest(configuration, request, servletResponse));
        return http
                .requestCache(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                // No servlet HttpSession; LDYN validates its hashed persistent session on every request.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(config -> config.csrfTokenRepository(csrf)
                        .ignoringRequestMatchers(new AntPathRequestMatcher("/api/v1/payments/webhook")))
                .headers(headers -> headers.addHeaderWriter((request, response) -> {
                    response.setHeader("X-Content-Type-Options", "nosniff");
                    response.setHeader("X-Frame-Options", "DENY");
                    response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
                    response.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
                    if (request.isSecure()) response.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
                }))
                .addFilter(corsFilter)
                .addFilterBefore(new SessionAuthenticationFilter(service, cookies, mapper, roles), AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.GET, "/api/v1/health", "/api/v1/ready", "/actuator/health", "/actuator/info", "/api/v1/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/products", "/api/v1/products/{slug}", "/api/v1/products/{slug}/reviews", "/api/v1/products/{slug}/questions", "/api/v1/knowledge", "/api/v1/knowledge/{slug}",
                                "/api/v1/categories", "/api/v1/categories/{slug}",
                                "/api/v1/collections", "/api/v1/collections/{slug}", "/api/v1/assets/{id}").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/logout",
                                "/api/v1/auth/email-verification/request", "/api/v1/auth/email-verification/confirm",
                                "/api/v1/auth/password-reset/request", "/api/v1/auth/password-reset/confirm").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/payments/webhook", "/api/v1/behavior/events").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/users/me").authenticated()
                        .requestMatchers("/api/v1/cart/**", "/api/v1/wishlist/**", "/api/v1/addresses/**", "/api/v1/checkout/**").authenticated()
                        .requestMatchers("/api/v1/orders/**").authenticated()
                        .requestMatchers("/api/v1/products/*/reviews", "/api/v1/products/*/questions").authenticated()
                        .requestMatchers("/api/v1/payments/**").authenticated()
                        .requestMatchers("/api/v1/finance/**").hasAnyRole("ADMIN", "FINANCE")
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) -> writeError(request, response, 401,
                                "AUTHENTICATION_REQUIRED", "Authentication is required"))
                        .accessDeniedHandler((request, response, exception) -> writeError(request, response, 403,
                                "ACCESS_DENIED", "Access is denied")))
                .build();
    }
    private void writeError(HttpServletRequest request, HttpServletResponse response, int status, String code, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), ApiError.of(code, message, RequestIdFilter.getRequestId(request)));
    }
}
