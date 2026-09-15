package com.ldyn.identity.web;

import com.ldyn.identity.application.AuthenticationService;
import com.ldyn.identity.application.AuthRateLimiter;
import com.ldyn.identity.domain.ChallengePurpose;
import com.ldyn.identity.web.dto.AcceptedResponse;
import com.ldyn.identity.web.dto.CsrfResponse;
import com.ldyn.identity.web.dto.CustomerResponse;
import com.ldyn.identity.web.dto.EmailRequest;
import com.ldyn.identity.web.dto.LoginRequest;
import com.ldyn.identity.web.dto.RegisterRequest;
import com.ldyn.identity.web.dto.ResetPasswordRequest;
import com.ldyn.identity.web.dto.TokenRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private static final Logger LOG = LoggerFactory.getLogger(AuthController.class);
    private final AuthenticationService service;
    private final AuthCookies cookies;
    private final AuthRateLimiter limiter;
    private final CsrfTokenRepository csrf;
    public AuthController(AuthenticationService service, AuthCookies cookies, AuthRateLimiter limiter, CsrfTokenRepository csrf) {
        this.service = service; this.cookies = cookies; this.limiter = limiter; this.csrf = csrf;
    }
    @GetMapping("/csrf")
    public CsrfResponse csrf(CsrfToken token) { return new CsrfResponse(token.getHeaderName(), token.getToken()); }

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse register(@Valid @RequestBody RegisterRequest body, HttpServletRequest request) {
        limiter.check("register", request.getRemoteAddr(), body.email());
        return CustomerResponse.from(service.register(body.email(), body.password()));
    }
    @PostMapping("/login")
    public CustomerResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        limiter.check("login", request.getRemoteAddr(), body.email());
        var grant = service.login(body.email(), body.password(), cookies.read(request));
        LOG.info("Customer login succeeded userId={}", grant.customer().id());
        cookies.issue(response, grant.secret());
        csrf.saveToken(null, request, response); // Obtain a new masked token after authentication.
        return CustomerResponse.from(grant.customer());
    }
    @PostMapping("/logout") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        service.revokeSession(cookies.read(request));
        cookies.clear(response);
        csrf.saveToken(null, request, response);
    }
    @PostMapping("/email-verification/request") @ResponseStatus(HttpStatus.ACCEPTED)
    public AcceptedResponse requestVerification(@Valid @RequestBody EmailRequest body, HttpServletRequest request) {
        limiter.check("verification-request", request.getRemoteAddr(), body.email());
        service.requestChallenge(body.email(), ChallengePurpose.VERIFY_EMAIL);
        return AcceptedResponse.generic();
    }
    @PostMapping("/email-verification/confirm") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verify(@Valid @RequestBody TokenRequest body, HttpServletRequest request) {
        limiter.check("verification-confirm", request.getRemoteAddr(), null);
        service.verifyEmail(body.token());
    }
    @PostMapping("/password-reset/request") @ResponseStatus(HttpStatus.ACCEPTED)
    public AcceptedResponse requestReset(@Valid @RequestBody EmailRequest body, HttpServletRequest request) {
        limiter.check("reset-request", request.getRemoteAddr(), body.email());
        service.requestChallenge(body.email(), ChallengePurpose.RESET_PASSWORD);
        return AcceptedResponse.generic();
    }
    @PostMapping("/password-reset/confirm") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody ResetPasswordRequest body, HttpServletRequest request, HttpServletResponse response) {
        limiter.check("reset-confirm", request.getRemoteAddr(), null);
        service.resetPassword(body.token(), body.newPassword());
        cookies.clear(response);
        csrf.saveToken(null, request, response);
    }
}
