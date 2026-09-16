package com.ldyn.identity.domain;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyTest {
    @Test void requiresMinimumLengthDigitAndSpecialCharacter() {
        assertThat(PasswordPolicy.accepts("short1!")).isFalse();
        assertThat(PasswordPolicy.accepts("password1!")).isTrue();
        assertThat(PasswordPolicy.accepts("password!")).isFalse();
        assertThat(PasswordPolicy.accepts("password1")).isFalse();
        assertThat(PasswordPolicy.accepts("1234567!")).isTrue();
        assertThat(PasswordPolicy.accepts("😀😀😀😀😀😀1!")).isTrue();
        assertThat(PasswordPolicy.accepts("password1 ")).isFalse();
        assertThat(PasswordPolicy.accepts("a".repeat(126) + "1!")).isTrue();
        assertThat(PasswordPolicy.accepts("a".repeat(127) + "1!")).isFalse();
        assertThat(PasswordPolicy.accepts(null)).isFalse();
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
