package com.telco.recharge.service;

import com.telco.recharge.domain.LineBalance;
import com.telco.recharge.domain.PhoneLine;
import com.telco.recharge.domain.RechargeResult;
import com.telco.recharge.domain.RechargeType;
import com.telco.recharge.repository.LineBalanceRepository;
import com.telco.recharge.repository.PhoneLineRepository;
import com.telco.recharge.repository.RechargeOperationRepository;
import com.telco.recharge.support.Timestamps;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Applies balance and data recharges to a phone line.
 *
 * <p>Unit rules: {@code BALANCE_USD} credits US dollars, {@code DATA_MB} credits megabytes and
 * {@code DATA_GB} credits gigabytes expressed in megabytes using the gigabyte definition of
 * 1 GB = 1024 MB.</p>
 */
@Service
public class RechargeService {

    private static final int MONEY_SCALE = 2;
    private static final BigDecimal MB_PER_GB = BigDecimal.valueOf(1024L);

    private final PhoneLineRepository lines;
    private final LineBalanceRepository balances;
    private final RechargeOperationRepository operations;

    public RechargeService(PhoneLineRepository lines,
                           LineBalanceRepository balances,
                           RechargeOperationRepository operations) {
        this.lines = lines;
        this.balances = balances;
        this.operations = operations;
    }

    @Transactional
    public RechargeResult recharge(String msisdn, RechargeType rechargeType, BigDecimal amountInput) {
        if (amountInput == null || amountInput.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("amountInput must be greater than 0");
        }

        PhoneLine line = lines.findByMsisdn(msisdn)
                .orElseThrow(() -> new LineNotFoundException(msisdn));
        LineBalance balance = balances.findByPhoneLineId(line.id())
                .orElseThrow(() -> new BalanceNotFoundException(msisdn));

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

    private BigDecimal normalizeMoney(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        }
        return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}