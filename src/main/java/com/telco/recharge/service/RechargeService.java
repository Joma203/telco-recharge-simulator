package com.telco.recharge.service;

import com.telco.recharge.domain.Customer;
import com.telco.recharge.domain.LineBalance;
import com.telco.recharge.domain.PhoneLine;
import com.telco.recharge.domain.RechargeResult;
import com.telco.recharge.domain.RechargeType;
import com.telco.recharge.repository.CustomerRepository;
import com.telco.recharge.repository.LineBalanceRepository;
import com.telco.recharge.repository.PhoneLineRepository;
import com.telco.recharge.repository.RechargeOperationRepository;
import com.telco.recharge.support.Timestamps;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class RechargeService {

    private static final int MONEY_SCALE = 2;
    private static final BigDecimal MB_PER_GB = BigDecimal.valueOf(1024L);
    private static final int MAX_ATTEMPTS = 6;
    private static final long BASE_BACKOFF_MS = 30L;

    private final CustomerRepository customers;
    private final PhoneLineRepository lines;
    private final LineBalanceRepository balances;
    private final RechargeOperationRepository operations;
    private final TransactionTemplate transactionTemplate;

    public RechargeService(CustomerRepository customers,
                           PhoneLineRepository lines,
                           LineBalanceRepository balances,
                           RechargeOperationRepository operations,
                           PlatformTransactionManager transactionManager) {
        this.customers = customers;
        this.lines = lines;
        this.balances = balances;
        this.operations = operations;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public RechargeResult recharge(String msisdn, RechargeType rechargeType, BigDecimal amountInput) {
        if (amountInput == null || amountInput.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("amountInput must be greater than 0");
        }

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return transactionTemplate.execute(status ->
                        doRechargeInTransaction(msisdn, rechargeType, amountInput)
                );
            } catch (RuntimeException ex) {
                if (!containsSqliteBusy(ex) || attempt == MAX_ATTEMPTS) {
                    throw ex;
                }
                sleepQuietly(BASE_BACKOFF_MS * attempt);
            }
        }
        throw new IllegalStateException("Unreachable recharge retry state");
    }

    private RechargeResult doRechargeInTransaction(String msisdn,
                                                   RechargeType rechargeType,
                                                   BigDecimal amountInput) {
        PhoneLine line = lines.findByMsisdn(msisdn)
                .orElseThrow(() -> new LineNotFoundException(msisdn));

        validateActiveCustomerAndLine(line);

        LineBalance balance = balances.findByPhoneLineId(line.id())
                .orElseGet(() -> initializeZeroBalance(line));

        BigDecimal normalizedInput = amountInput.stripTrailingZeros();
        BigDecimal convertedUsd = null;
        BigDecimal convertedMb = null;
        BigDecimal currentBalanceUsd = normalizeMoney(balance.balanceUsd());
        BigDecimal newBalanceUsd = currentBalanceUsd;
        long newDataMb = balance.dataMb();

        switch (rechargeType) {
            case BALANCE_USD -> {
                convertedUsd = normalizeMoney(normalizedInput);
                newBalanceUsd = normalizeMoney(currentBalanceUsd.add(convertedUsd));
            }
            case DATA_MB -> {
                convertedMb = normalizedInput;
                long addedMb = normalizedInput.setScale(0, RoundingMode.HALF_UP).longValueExact();
                newDataMb = balance.dataMb() + addedMb;
            }
            case DATA_GB -> {
                convertedMb = normalizedInput.multiply(MB_PER_GB).stripTrailingZeros();
                long addedMb = convertedMb.setScale(0, RoundingMode.HALF_UP).longValueExact();
                newDataMb = balance.dataMb() + addedMb;
            }
        }

        balances.updateBalance(line.id(), newBalanceUsd, newDataMb);

        long operationId = operations.insert(line.id(), rechargeType, amountInput, convertedUsd, convertedMb);

        return new RechargeResult(
                operationId,
                line.msisdn(),
                rechargeType,
                amountInput,
                convertedUsd,
                convertedMb,
                newBalanceUsd,
                newDataMb,
                Timestamps.parse(Timestamps.now()));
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