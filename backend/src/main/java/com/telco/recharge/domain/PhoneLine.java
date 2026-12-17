package com.telco.recharge.domain;

import java.time.Instant;

public record PhoneLine(
        long id,
        long customerId,
        String msisdn,
        LineStatus lineStatus,
        boolean primary,
        Instant activatedAt) {
}
