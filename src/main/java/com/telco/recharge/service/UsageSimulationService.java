package com.telco.recharge.service;

import com.telco.recharge.domain.Customer;
import com.telco.recharge.domain.LineBalance;
import com.telco.recharge.domain.PhoneLine;
import com.telco.recharge.domain.RateTariff;
import com.telco.recharge.domain.TransactionStatus;
import com.telco.recharge.domain.TransactionType;
import com.telco.recharge.domain.UsageSimulationResult;
import com.telco.recharge.repository.CustomerRepository;
import com.telco.recharge.repository.LineBalanceRepository;
import com.telco.recharge.repository.PhoneLineRepository;
import com.telco.recharge.repository.RateTariffRepository;
import com.telco.recharge.repository.UsageTransactionRepository;
import com.telco.recharge.support.Timestamps;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Service
public class UsageSimulationService {

    private static final int MONEY_SCALE = 2;
    private static final int MAX_ATTEMPTS = 6;
    private static final long BASE_BACKOFF_MS = 30L;

    private final CustomerRepository customers;
    private final PhoneLineRepository lines;
    private final LineBalanceRepository balances;
    private final RateTariffRepository tariffs;
    private final UsageTransactionRepository transactions;
    private final ChargeCalculator calculator;
    private final TransactionTemplate transactionTemplate;

    public UsageSimulationService(CustomerRepository customers,
                                  PhoneLineRepository lines,
                                  LineBalanceRepository balances,
                                  RateTariffRepository tariffs,
                                  UsageTransactionRepository transactions,
                                  ChargeCalculator calculator,
                                  PlatformTransactionManager transactionManager) {
        this.customers = customers;
        this.lines = lines;
        this.balances = balances;
        this.tariffs = tariffs;
        this.transactions = transactions;
        this.calculator = calculator;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public UsageSimulationResult simulate(String msisdn, TransactionType transactionType, BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("quantity must be greater than 0");
        }

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return transactionTemplate.execute(status ->
                        doSimulateInTransaction(msisdn, transactionType, quantity)
                );
            } catch (RuntimeException ex) {
                if (!containsSqliteBusy(ex) || attempt == MAX_ATTEMPTS) {
                    throw ex;
                }
                sleepQuietly(BASE_BACKOFF_MS * attempt);
            }
        }
        throw new IllegalStateException("Unreachable simulation retry state");
    }

    private UsageSimulationResult doSimulateInTransaction(String msisdn,
                                                          TransactionType transactionType,
                                                          BigDecimal quantity) {
        PhoneLine line = lines.findByMsisdn(msisdn)
                .orElseThrow(() -> new LineNotFoundException(msisdn));

        validateActiveCustomerAndLine(line);

        RateTariff tariff = tariffs.findByTransactionType(transactionType);
        if (tariff == null) {
            throw new IllegalStateException("No tariff configured for " + transactionType);
        }

        LineBalance balance = balances.findByPhoneLineId(line.id())
                .orElseGet(() -> initializeZeroBalance(line));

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
                long requestedMb = quantity.setScale(0, RoundingMode.HALF_UP).longValueExact();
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

    private void validateActiveCustomerAndLine(PhoneLine line) {
        Customer customer = customers.findById(line.customerId())
                .orElseThrow(() -> new IllegalStateException("Customer not found for line " + line.msisdn()));

        if ("BLOCKED".equalsIgnoreCase(String.valueOf(customer.status()))) {
            throw new OperationNotAllowedException("Customer is BLOCKED for msisdn " + line.msisdn());
        }
        if ("SUSPENDED".equalsIgnoreCase(String.valueOf(line.lineStatus()))) {
            throw new OperationNotAllowedException("Phone line is SUSPENDED for msisdn " + line.msisdn());
        }
    }

    private LineBalance initializeZeroBalance(PhoneLine line) {
        BigDecimal zeroUsd = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        balances.insert(line.id(), zeroUsd, 0L);
        return balances.findByPhoneLineId(line.id())
                .orElseThrow(() -> new IllegalStateException("Failed to initialize balance for line " + line.msisdn()));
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

    private boolean containsSqliteBusy(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && (message.contains("SQLITE_BUSY") || message.contains("database is locked"))) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}