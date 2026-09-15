package com.ldyn.identity.domain;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyTest {
    @Test void allowsPassphrasesWithoutCompositionRulesAndRejectsUnsafeLengths() {
        assertThat(PasswordPolicy.accepts("a".repeat(15))).isTrue();
        assertThat(PasswordPolicy.accepts("long passphrase with spaces" )).isTrue();
        assertThat(PasswordPolicy.accepts("x".repeat(128))).isTrue();
        assertThat(PasswordPolicy.accepts("x".repeat(129))).isFalse();
        assertThat(PasswordPolicy.accepts("x".repeat(14))).isFalse();
        assertThat(PasswordPolicy.accepts(null)).isFalse();
        assertThat(PasswordPolicy.accepts("😀".repeat(8))).isFalse();
        assertThat(PasswordPolicy.accepts("😀".repeat(15))).isTrue();
    }
    @Test void argon2SaltsHashesAndVerifiesTheEntirePassword() {
        var encoder = new Argon2PasswordEncoder(16, 32, 1, 32768, 3);
        String password = "x".repeat(100) + "last characters";
        String hash = encoder.encode(password);
        assertThat(hash).startsWith("$argon2id$v=19$m=32768,t=3,p=1$");
        assertThat(hash).isNotEqualTo(encoder.encode(password));
        assertThat(encoder.matches(password, hash)).isTrue();
        assertThat(encoder.matches("x".repeat(100) + "different suffix", hash)).isFalse();
    }
}
