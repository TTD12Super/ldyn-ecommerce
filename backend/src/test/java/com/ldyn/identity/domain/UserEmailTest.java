package com.ldyn.identity.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserEmailTest {

    @Test
    void normalizesWhitespaceAndCaseForStableIdentity() {
        assertThat(new UserEmail("  Customer@Example.COM ").value())
                .isEqualTo("customer@example.com");
    }

    @Test
    void rejectsNullAndBlankValues() {
        assertThatThrownBy(() -> new UserEmail(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UserEmail("   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsValuesLongerThanTheDatabaseColumn() {
        assertThatThrownBy(() -> new UserEmail("a".repeat(321)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
