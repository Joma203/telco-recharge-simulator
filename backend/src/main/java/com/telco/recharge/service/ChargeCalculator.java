package com.telco.recharge.service;

import com.telco.recharge.domain.RateTariff;
import com.telco.recharge.domain.RechargeType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Component
public class ChargeCalculator {

    private static final int MONEY_SCALE = 2;
    private static final BigDecimal MB_PER_GB = BigDecimal.valueOf(1024L);

    public BigDecimal charge(RateTariff tariff, BigDecimal quantity) {
        Objects.requireNonNull(tariff, "tariff must not be null");
        return calculateChargeUsd(quantity, tariff.costUsd());
    }

    public BigDecimal calculateChargeUsd(BigDecimal quantity, BigDecimal unitCostUsd) {
        validatePositive(quantity, "quantity");
        validateNonNegative(unitCostUsd, "unitCostUsd");
        return quantity.multiply(unitCostUsd).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public BigDecimal convertGbToMb(BigDecimal gigabytes) {
        validatePositive(gigabytes, "gigabytes");
        return gigabytes.multiply(MB_PER_GB).stripTrailingZeros();
    }

    public BigDecimal convertRechargeToUsd(RechargeType type, BigDecimal amountInput) {
        Objects.requireNonNull(type, "rechargeType must not be null");
        validatePositive(amountInput, "amountInput");
        return switch (type) {
            case BALANCE_USD -> amountInput.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
            case DATA_MB, DATA_GB -> BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        };
    }

    public BigDecimal convertRechargeToMb(RechargeType type, BigDecimal amountInput) {
        Objects.requireNonNull(type, "rechargeType must not be null");
        validatePositive(amountInput, "amountInput");
        return switch (type) {
            case BALANCE_USD -> BigDecimal.ZERO;
            case DATA_MB -> amountInput.stripTrailingZeros();
            case DATA_GB -> convertGbToMb(amountInput);
        };
    }

    private void validatePositive(BigDecimal value, String field) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(field + " must be greater than 0");
        }
    }

    private void validateNonNegative(BigDecimal value, String field) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(field + " must not be negative");
        }
    }
}