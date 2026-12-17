package com.telco.recharge.web.dto;

import com.telco.recharge.domain.RateTariff;

import java.math.BigDecimal;

public record RateTariffResponse(
        long id,
        String transactionType,
        String unitLabel,
        BigDecimal costUsd,
        boolean active) {

    public static RateTariffResponse from(RateTariff tariff) {
        return new RateTariffResponse(
                tariff.id(),
                tariff.transactionType().name(),
                tariff.unitLabel(),
                tariff.costUsd(),
                tariff.active());
    }
}
