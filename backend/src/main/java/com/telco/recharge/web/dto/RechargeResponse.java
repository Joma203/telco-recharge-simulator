package com.telco.recharge.web.dto;

import com.telco.recharge.domain.RechargeResult;

import java.math.BigDecimal;
import java.time.Instant;

public record RechargeResponse(
        long operationId,
        String msisdn,
        String rechargeType,
        BigDecimal amountInput,
        BigDecimal convertedUsd,
        BigDecimal convertedMb,
        BigDecimal balanceUsd,
        long dataMb,
        Instant createdAt) {

    public static RechargeResponse from(RechargeResult result) {
        return new RechargeResponse(
                result.operationId(),
                result.msisdn(),
                result.rechargeType().name(),
                result.amountInput(),
                result.convertedUsd(),
                result.convertedMb(),
                result.balanceUsd(),
                result.dataMb(),
                result.createdAt());
    }
}
