package com.telco.recharge.domain;

import java.math.BigDecimal;
import java.time.Instant;

public record RechargeResult(
        long operationId,
        String msisdn,
        RechargeType rechargeType,
        BigDecimal amountInput,
        BigDecimal convertedUsd,
        BigDecimal convertedMb,
        BigDecimal balanceUsd,
        long dataMb,
        Instant createdAt) {
}
