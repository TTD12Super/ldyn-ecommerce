package com.ldyn.identity.web;

import com.ldyn.identity.infrastructure.AuthProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class AuthCookies {
    private final AuthProperties properties;
    public AuthCookies(AuthProperties properties) { this.properties = properties; }
    public String read(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        String value = null;
        for (Cookie cookie : request.getCookies()) {
            if (properties.sessionCookieName().equals(cookie.getName())) {
                if (value != null) return null; // Reject ambiguous cookie injection.
                value = cookie.getValue();
            }
        }
        return value;
    }
    public void issue(HttpServletResponse response, String secret) { write(response, secret, properties.sessionTtl()); }
    public void clear(HttpServletResponse response) { write(response, "", Duration.ZERO); }
    private void write(HttpServletResponse response, String value, Duration maxAge) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(properties.sessionCookieName(), value)
                .httpOnly(true).secure(!properties.localHttp()).sameSite("Lax").path("/").maxAge(maxAge).build().toString());
    }
}
