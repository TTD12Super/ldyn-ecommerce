package com.ldyn.identity.web.dto;

import com.ldyn.identity.infrastructure.CustomerRepository.Customer;
import java.time.Instant;
import java.util.UUID;

public record CustomerResponse(UUID id, String email, boolean emailVerified, Instant createdAt) {
    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(customer.id(), customer.email(), customer.emailVerified(), customer.createdAt());
    }
}
