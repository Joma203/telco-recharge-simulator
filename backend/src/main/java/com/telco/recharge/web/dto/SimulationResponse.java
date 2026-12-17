package com.telco.recharge.web.dto;

import com.telco.recharge.domain.UsageSimulationResult;

import java.math.BigDecimal;
import java.time.Instant;

public record SimulationResponse(
        long transactionId,
        String msisdn,
        String transactionType,
        BigDecimal quantity,
        BigDecimal chargedUsd,
        BigDecimal dataMbConsumed,
        String status,
        String failureReason,
        BigDecimal balanceUsd,
        long dataMb,
        Instant createdAt) {

    public static SimulationResponse from(UsageSimulationResult result) {
        return new SimulationResponse(
                result.transactionId(),
                result.msisdn(),
                result.transactionType().name(),
                result.quantity(),
                result.chargedUsd(),
                result.dataMbConsumed(),
                result.status().name(),
                result.failureReason(),
                result.balanceUsd(),
                result.dataMb(),
                result.createdAt());
    }
}
