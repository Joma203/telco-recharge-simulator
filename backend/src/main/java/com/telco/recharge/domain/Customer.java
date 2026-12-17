package com.telco.recharge.domain;

import java.time.Instant;

public record Customer(
        long id,
        String fullName,
        String documentNumber,
        String email,
        CustomerStatus status,
        Instant createdAt) {
}
