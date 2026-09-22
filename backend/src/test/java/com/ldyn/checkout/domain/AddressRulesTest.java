package com.ldyn.checkout.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AddressRulesTest {
    @Test
    void normalizesVietnameseDomesticPhones() {
        assertThat(AddressRules.phone("0901 234-567")).isEqualTo("+84901234567");
        assertThat(AddressRules.phone("+84 901 234 567")).isEqualTo("+84901234567");
    }

    @Test
    void rejectsMalformedAndControlInput() {
        assertThatThrownBy(() -> AddressRules.phone("12345")).isInstanceOf(AddressFailure.class);
        assertThatThrownBy(() -> AddressRules.text("name\nwith-control", "name", 160)).isInstanceOf(AddressFailure.class);
        assertThatThrownBy(() -> AddressRules.code("district/1")).isInstanceOf(AddressFailure.class);
    }

    @Test
    void collapsesWhitespaceWithoutChangingMeaning() {
        assertThat(AddressRules.text("  Nguyen   Van A ", "name", 160)).isEqualTo("Nguyen Van A");
    }
}
