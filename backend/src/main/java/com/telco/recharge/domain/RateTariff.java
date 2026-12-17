package com.telco.recharge.domain;

import java.math.BigDecimal;

public record RateTariff(
        long id,
        TransactionType transactionType,
        String unitLabel,
        BigDecimal costUsd,
        boolean active) {
}
