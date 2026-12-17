package com.telco.recharge.domain;

import java.math.BigDecimal;
import java.time.Instant;

public record UsageSimulationResult(
        long transactionId,
        String msisdn,
        TransactionType transactionType,
        BigDecimal quantity,
        BigDecimal chargedUsd,
        BigDecimal dataMbConsumed,
        TransactionStatus status,
        String failureReason,
        BigDecimal balanceUsd,
        long dataMb,
        Instant createdAt) {
}
