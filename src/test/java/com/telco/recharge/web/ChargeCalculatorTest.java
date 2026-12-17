package com.telco.recharge.web;

import com.telco.recharge.domain.RateTariff;
import com.telco.recharge.domain.RechargeType;
import com.telco.recharge.domain.TransactionType;
import com.telco.recharge.service.ChargeCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChargeCalculatorTest {

    private ChargeCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new ChargeCalculator();
    }

    @Test
    void calculatesChargeWithHalfUpRoundingAndScaleTwo() {
        RateTariff tariff = new RateTariff(1L, TransactionType.CALL_MIN, "min", new BigDecimal("0.155"), true);

        BigDecimal result = calculator.charge(tariff, new BigDecimal("3"));

        assertBigDecimalEquals(new BigDecimal("0.47"), result);
    }

    @Test
    void convertsGbToMbUsingBinaryFactor1024() {
        assertBigDecimalEquals(new BigDecimal("1024"), calculator.convertGbToMb(new BigDecimal("1")));
        assertBigDecimalEquals(new BigDecimal("2560"), calculator.convertGbToMb(new BigDecimal("2.5")));
        assertBigDecimalEquals(new BigDecimal("1024"), calculator.convertRechargeToMb(RechargeType.DATA_GB, BigDecimal.ONE));
    }

    @Test
    void rejectsNonPositiveQuantities() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculateChargeUsd(BigDecimal.ZERO, new BigDecimal("0.10")));
        assertThrows(IllegalArgumentException.class,
                () -> calculator.convertGbToMb(new BigDecimal("-1")));
    }

    private void assertBigDecimalEquals(BigDecimal expected, BigDecimal actual) {
        assertEquals(0, expected.compareTo(actual),
                () -> "Expected <" + expected + "> but was <" + actual + ">");
    }
}