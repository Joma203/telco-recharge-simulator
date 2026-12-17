package com.telco.recharge.web.dto;

import com.telco.recharge.domain.TransactionType;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * @param transactionType billable unit to simulate
 * @param quantity         minutes, number of SMS or megabytes
 */
public record SimulateTransactionRequest(
        @NotNull(message = "transactionType is required") TransactionType transactionType,
        @NotNull(message = "quantity is required") BigDecimal quantity) {
}
