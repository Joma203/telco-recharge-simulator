package com.telco.recharge.domain;

import java.math.BigDecimal;
import java.time.Instant;

public record LineBalance(
        long id,
        long phoneLineId,
        BigDecimal balanceUsd,
        long dataMb,
        Instant updatedAt) {
}
