package com.telco.recharge.service;

import com.telco.recharge.domain.LineBalance;
import com.telco.recharge.domain.PhoneLine;
import com.telco.recharge.domain.RateTariff;
import com.telco.recharge.domain.TransactionStatus;
import com.telco.recharge.domain.TransactionType;
import com.telco.recharge.domain.UsageSimulationResult;
import com.telco.recharge.repository.LineBalanceRepository;
import com.telco.recharge.repository.PhoneLineRepository;
import com.telco.recharge.repository.RateTariffRepository;
import com.telco.recharge.repository.UsageTransactionRepository;
import com.telco.recharge.support.Timestamps;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Simulates network usage against a line: minutes, SMS or megabytes.
 *
 * <p>Navigation is consumed from the data package first; whatever does not fit is billed per
 * megabyte against the USD balance. A simulation that cannot be paid is rejected and recorded.</p>
 */
@Service
public class UsageSimulationService {

    private static final int MONEY_SCALE = 2;

    private final PhoneLineRepository lines;
    private final LineBalanceRepository balances;
    private final RateTariffRepository tariffs;
    private final UsageTransactionRepository transactions;
    private final ChargeCalculator calculator;

    public UsageSimulationService(PhoneLineRepository lines,
                                  LineBalanceRepository balances,
                                  RateTariffRepository tariffs,
                                  UsageTransactionRepository transactions,
                                  ChargeCalculator calculator) {
        this.lines = lines;
        this.balances = balances;
        this.tariffs = tariffs;
        this.transactions = transactions;
        this.calculator = calculator;
    }

    @Transactional
    public UsageSimulationResult simulate(String msisdn, TransactionType transactionType, BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("quantity must be greater than 0");
        }

        PhoneLine line = lines.findByMsisdn(msisdn)
                .orElseThrow(() -> new LineNotFoundException(msisdn));
        LineBalance balance = balances.findByPhoneLineId(line.id())
                .orElseThrow(() -> new BalanceNotFoundException(msisdn));
        RateTariff tariff = tariffs.findByTransactionType(transactionType);
        if (tariff == null) {
            throw new IllegalStateException("No tariff configured for " + transactionType);
        }

        BigDecimal currentBalanceUsd = normalizeMoney(balance.balanceUsd());
        long currentDataMb = balance.dataMb();

        BigDecimal newBalanceUsd = currentBalanceUsd;
        long newDataMb = currentDataMb;
        BigDecimal chargedUsd = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        BigDecimal dataMbConsumed = BigDecimal.ZERO;

        switch (transactionType) {
            case CALL_MIN, SMS -> {
                BigDecimal charge = normalizeMoney(calculator.charge(tariff, quantity));
                if (charge.compareTo(currentBalanceUsd) > 0) {
                    return rejected(line, transactionType, quantity, currentBalanceUsd, currentDataMb);
                }
                chargedUsd = charge;
                newBalanceUsd = normalizeMoney(currentBalanceUsd.subtract(charge));
            }
            case NAVIGATION_MB -> {
                long requestedMb = quantity.longValue();
                long fromPackage = Math.min(currentDataMb, requestedMb);
                long excessMb = requestedMb - fromPackage;
                BigDecimal charge = excessMb > 0
                        ? normalizeMoney(calculator.charge(tariff, BigDecimal.valueOf(excessMb)))
                        : BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
                if (charge.compareTo(currentBalanceUsd) > 0) {
                    return rejected(line, transactionType, quantity, currentBalanceUsd, currentDataMb);
                }
                chargedUsd = charge;
                dataMbConsumed = BigDecimal.valueOf(requestedMb);
                newDataMb = currentDataMb - fromPackage;
                newBalanceUsd = normalizeMoney(currentBalanceUsd.subtract(charge));
            }
        }

        balances.updateBalance(line.id(), newBalanceUsd, newDataMb);
        long transactionId = transactions.insert(
                line.id(),
                transactionType,
                quantity,
                chargedUsd,
                dataMbConsumed,
                TransactionStatus.COMPLETED,
                null);

        Instant now = Instant.now();
        return new UsageSimulationResult(
                transactionId,
                line.msisdn(),
                transactionType,
                quantity,
                chargedUsd,
                dataMbConsumed,
                TransactionStatus.COMPLETED,
                null,
                newBalanceUsd,
                newDataMb,
                now);
    }

    private UsageSimulationResult rejected(PhoneLine line,
                                           TransactionType transactionType,
                                           BigDecimal quantity,
                                           BigDecimal currentBalanceUsd,
                                           long currentDataMb) {
        String reason = "INSUFFICIENT_BALANCE";
        BigDecimal zeroUsd = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        long transactionId = transactions.insert(
                line.id(),
                transactionType,
                quantity,
                zeroUsd,
                BigDecimal.ZERO,
                TransactionStatus.REJECTED,
                reason);

        return new UsageSimulationResult(
                transactionId,
                line.msisdn(),
                transactionType,
                quantity,
                zeroUsd,
                BigDecimal.ZERO,
                TransactionStatus.REJECTED,
                reason,
                currentBalanceUsd,
                currentDataMb,
                Timestamps.parse(Timestamps.now()));
    }

    private BigDecimal normalizeMoney(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        }
        return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}