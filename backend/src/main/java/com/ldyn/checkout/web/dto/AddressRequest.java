package com.ldyn.checkout.web.dto;

public record AddressRequest(String recipientName, String phone, String provinceCode, String provinceName,
        String wardCode, String wardName, String addressLine, String postalCode, String label, boolean isDefault) { }
