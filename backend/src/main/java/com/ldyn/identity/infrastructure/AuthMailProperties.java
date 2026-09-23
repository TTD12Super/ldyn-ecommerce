package com.ldyn.identity.infrastructure;

import java.net.URI;
import java.nio.file.Path;
import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("ldyn.auth.mail")
public record AuthMailProperties(String adapter, String from, String fromName, String publicBaseUrl, String directory) {
    public AuthMailProperties {
        adapter = adapter == null || adapter.isBlank() ? "disabled" : adapter.trim().toLowerCase(Locale.ROOT);
        from = from == null || from.isBlank() ? "no-reply@local.ldyn" : from.trim();
        fromName = fromName == null || fromName.isBlank() ? "LDYN" : fromName.trim();
        publicBaseUrl = publicBaseUrl == null || publicBaseUrl.isBlank() ? "http://127.0.0.1:5173" : publicBaseUrl.trim();
        directory = directory == null || directory.isBlank() ? Path.of(System.getProperty("java.io.tmpdir"), "ldyn-mailbox").toString() : directory.trim();
        if (!java.util.Set.of("disabled", "file", "smtp").contains(adapter)) {
            throw new IllegalArgumentException("Unsupported authentication mail adapter");
        }
        rejectHeaderInjection(from, "mail from");
        rejectHeaderInjection(fromName, "mail from name");
        URI uri = URI.create(publicBaseUrl);
        if (!java.util.Set.of("http", "https").contains(uri.getScheme()) || uri.getHost() == null
                || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException("Authentication mail publicBaseUrl must be an absolute HTTP(S) URL without credentials or query data");
        }
    }

    private static void rejectHeaderInjection(String value, String field) {
        if (value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0) {
            throw new IllegalArgumentException("Invalid " + field);
        }
    }
}
