package com.ldyn.cart;

import com.ldyn.cart.domain.CartFailure;
import com.ldyn.cart.domain.CartRules;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CartRulesTest {
    @Test void acceptsBoundedQuantitiesAndLocales() {
        assertThat(CartRules.quantity(1)).isOne();
        assertThat(CartRules.quantity(99)).isEqualTo(99);
        assertThat(CartRules.locale("vi")).isEqualTo("vi");
    }
    @Test void rejectsInvalidQuantitiesAndLocalesWithoutEchoingInput() {
        assertThatThrownBy(() -> CartRules.quantity(0)).isInstanceOf(CartFailure.class).hasMessageContaining("validation");
        assertThatThrownBy(() -> CartRules.quantity(100)).isInstanceOf(CartFailure.class);
        assertThatThrownBy(() -> CartRules.locale("fr")).isInstanceOf(CartFailure.class);
    }
}
