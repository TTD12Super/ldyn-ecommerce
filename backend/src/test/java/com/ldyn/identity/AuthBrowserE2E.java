package com.ldyn.identity;

import com.ldyn.identity.domain.ChallengePurpose;
import com.ldyn.identity.support.AuthPostgresSupport;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.web.server.LocalServerPort;
import static org.assertj.core.api.Assertions.assertThat;

/** Explicit browser gate: mvn -Dit.test=AuthBrowserE2E verify; requires e2e Node/Chromium setup. */
class AuthBrowserE2E extends AuthPostgresSupport {
    @LocalServerPort private int port;
    @Test @Timeout(90)
    void customerAuthenticationWorksInChromium() throws Exception {
        String node = System.getenv().getOrDefault("LDYN_NODE_BIN", "node");
        Path script = Path.of("..", "e2e", "auth-browser-smoke.mjs").toAbsolutePath();
        Process process = new ProcessBuilder(node, script.toString(), "http://localhost:" + port)
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        boolean passed = false;
        try (var output = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
             var input = new PrintWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8), true)) {
            String line;
            while ((line = output.readLine()) != null) {
                if (line.equals("PASS")) { passed = true; continue; }
                ChallengePurpose purpose = ChallengePurpose.valueOf(line);
                String token = mailbox.token("browser@example.com", purpose);
                assertThat(token != null).as("challenge delivered to test mailbox").isTrue();
                input.println(token);
            }
            assertThat(process.waitFor(10, TimeUnit.SECONDS)).isTrue();
            assertThat(process.exitValue()).isZero();
            assertThat(passed).as("browser completed the customer authentication flow").isTrue();
        } finally { process.destroyForcibly(); }
    }
}
