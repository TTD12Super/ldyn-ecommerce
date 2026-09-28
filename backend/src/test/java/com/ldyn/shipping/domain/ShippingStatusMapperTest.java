package com.ldyn.shipping.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ShippingStatusMapperTest {
    @Test
    void mapsProviderStatusesToNormalizedLifecycle() {
        assertThat(ShippingStatusMapper.normalize("waiting_pickup")).isEqualTo(ShipmentStatus.WAITING_PICKUP);
        assertThat(ShippingStatusMapper.normalize("OUT-FOR-DELIVERY")).isEqualTo(ShipmentStatus.OUT_FOR_DELIVERY);
        assertThat(ShippingStatusMapper.normalize("delivery_success")).isEqualTo(ShipmentStatus.DELIVERED);
    }

    @Test
    void rejectsUnknownStatuses() {
        assertThatThrownBy(() -> ShippingStatusMapper.normalize("unknown"))
                .isInstanceOf(ShippingFailure.class)
                .hasMessage("SHIPPING_STATUS_UNSUPPORTED");
    }
}
