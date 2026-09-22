package com.ldyn.checkout.web.dto;

import com.ldyn.checkout.infrastructure.CheckoutRepository.Address;
import java.time.Instant;
import java.util.UUID;

public record AddressResponse(UUID id, String recipientName, String phone, String provinceCode, String provinceName,
        String wardCode, String wardName, String addressLine, String postalCode, String label, boolean isDefault,
        Instant createdAt, Instant updatedAt) {
    public static AddressResponse from(Address value) {
        return new AddressResponse(value.id(), value.recipientName(), value.phone(), value.provinceCode(), value.provinceName(), value.wardCode(), value.wardName(), value.addressLine(), value.postalCode(), value.label(), value.defaultAddress(), value.createdAt(), value.updatedAt());
    }
}
