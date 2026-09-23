package com.ldyn.identity.infrastructure;

import com.ldyn.identity.domain.ChallengePurpose;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.web.util.HtmlUtils;

final class AuthEmailTemplate {
    private AuthEmailTemplate() { }

    static String subject(ChallengePurpose purpose) {
        return purpose == ChallengePurpose.VERIFY_EMAIL
                ? "Verify your LDYN account" : "Reset your LDYN password";
    }

    static String link(AuthMailProperties properties, ChallengePurpose purpose, String token) {
        String path = purpose == ChallengePurpose.VERIFY_EMAIL ? "/verify-email" : "/reset-password";
        return properties.publicBaseUrl() + path + "?token="
                + URLEncoder.encode(token, StandardCharsets.UTF_8);
    }

    static String plainText(ChallengePurpose purpose, String link, Instant expiresAt) {
        String action = purpose == ChallengePurpose.VERIFY_EMAIL ? "verify your email" : "reset your password";
        return "Hello,\n\nUse the link below to " + action + " for your LDYN account:\n"
                + link + "\n\nThis link expires at " + expiresAt + ".\n"
                + "If you did not request this, you can safely ignore this email.\n";
    }

    static String html(ChallengePurpose purpose, String link, Instant expiresAt) {
        String action = purpose == ChallengePurpose.VERIFY_EMAIL ? "Verify email" : "Reset password";
        String safeLink = HtmlUtils.htmlEscape(link);
        String safeExpiry = HtmlUtils.htmlEscape(expiresAt.toString());
        return "<!doctype html><html><body style=\"font-family:Arial,sans-serif;color:#173c35;line-height:1.6\">"
                + "<h1>LDYN</h1><p>Hello,</p><p>Use the button below to continue.</p>"
                + "<p><a href=\"" + safeLink + "\" style=\"display:inline-block;padding:12px 20px;background:#173c35;color:#fff;text-decoration:none\">"
                + action + "</a></p><p>If the button does not work, open this link:</p>"
                + "<p>" + safeLink + "</p><p>This link expires at " + safeExpiry + ".</p>"
                + "<p>If you did not request this, you can safely ignore this email.</p></body></html>";
    }
}
