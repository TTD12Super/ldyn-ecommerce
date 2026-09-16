package com.ldyn.catalog.domain;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductStatusTest {
    @Test
    void allowsOnlyTheTask007LifecycleTransitions() {
        assertThat(ProductStatus.DRAFT.publish()).isEqualTo(ProductStatus.PUBLISHED);
        assertThat(ProductStatus.DRAFT.archive()).isEqualTo(ProductStatus.ARCHIVED);
        assertThat(ProductStatus.PUBLISHED.archive()).isEqualTo(ProductStatus.ARCHIVED);
        assertThat(ProductStatus.PUBLISHED.publiclyVisible()).isTrue();
        assertThat(ProductStatus.DRAFT.publiclyVisible()).isFalse();
        assertThat(ProductStatus.ARCHIVED.publiclyVisible()).isFalse();
    }

    @Test
    void rejectsInvalidAndTerminalTransitionsWithStableDomainError() {
        List<Runnable> actions = List.of(() -> ProductStatus.PUBLISHED.publish(),
                () -> ProductStatus.ARCHIVED.publish(), () -> ProductStatus.ARCHIVED.archive(),
                () -> ProductStatus.PUBLISHED.requireEditable(), () -> ProductStatus.ARCHIVED.requireEditable());
        for (Runnable action : actions) {
            assertThatThrownBy(action::run).isInstanceOfSatisfying(CatalogFailure.class,
                    failure -> assertThat(failure.code()).isEqualTo("INVALID_PRODUCT_STATE"));
        }
    }
}
