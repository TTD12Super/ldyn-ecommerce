package com.ldyn.identity.infrastructure;

import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class TokenSecretsTest {
    @Test void tokensHave256BitsOfRandomMaterialAndHashesCannotBePresentedAsCredentials() {
        var secrets = new TokenSecrets();
        var values = new HashSet<String>();
        for (int i = 0; i < 100; i++) {
            String token = secrets.generate();
            assertThat(secrets.wellFormed(token)).isTrue();
            assertThat(java.util.Base64.getUrlDecoder().decode(token)).hasSize(32);
            assertThat(secrets.hash(token)).hasSize(64).isNotEqualTo(token);
            assertThat(secrets.wellFormed(secrets.hash(token))).isFalse();
            values.add(token);
        }
        assertThat(values).hasSize(100);
        assertThat(secrets.wellFormed(null)).isFalse();
        assertThat(secrets.wellFormed("../injected")).isFalse();
    }
}
