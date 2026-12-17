package com.telco.recharge.web;

import com.telco.recharge.AbstractApiTest;
import com.telco.recharge.web.dto.CustomerResponse;
import com.telco.recharge.web.dto.RechargeResponse;
import com.telco.recharge.web.dto.SimulationResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.List;
import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionsAndConcurrencyTest extends AbstractApiTest {

    @Test
    void recordsRejectedSimulationWithoutChangingBalance() {
        CustomerResponse before = get("/api/customers?msisdn=" + ACTIVE_MSISDN, CustomerResponse.class);
        BigDecimal balanceBefore = balanceOf(before).balanceUsd();
        long dataBefore = balanceOf(before).dataMb();
        int txCountBefore = get("/api/lines/" + ACTIVE_MSISDN + "/transactions", Object[].class).length;

        SimulationResponse response = post(
                "/api/lines/" + ACTIVE_MSISDN + "/transactions/simulate",
                Map.of("transactionType", "CALL_MIN", "quantity", 999_999),
                SimulationResponse.class
        );

        assertThat(response.status()).isEqualTo("REJECTED");
        assertThat(response.chargedUsd()).isEqualByComparingTo("0.00");
        assertThat(response.balanceUsd()).isEqualByComparingTo(balanceBefore);
        assertThat(response.dataMb()).isEqualTo(dataBefore);

        Object[] txAfter = get("/api/lines/" + ACTIVE_MSISDN + "/transactions", Object[].class);
        assertThat(txAfter).hasSize(txCountBefore + 1);
    }

    @Test
    void concurrentRechargesDoNotLoseUpdates() throws Exception {
        CustomerResponse before = get("/api/customers?msisdn=" + ACTIVE_MSISDN, CustomerResponse.class);
        BigDecimal balanceBefore = balanceOf(before).balanceUsd();

        int threads = 6;
        BigDecimal eachRecharge = new BigDecimal("1.00");

        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            List<Callable<RechargeResponse>> tasks = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                tasks.add(() -> post(
                        "/api/lines/" + ACTIVE_MSISDN + "/recharges",
                        Map.of("rechargeType", "BALANCE_USD", "amountInput", eachRecharge),
                        RechargeResponse.class
                ));
            }

            List<Future<RechargeResponse>> futures = executor.invokeAll(tasks);
            for (Future<RechargeResponse> future : futures) {
                assertThat(future.get().operationId()).isPositive();
            }
        }

        CustomerResponse after = get("/api/customers?msisdn=" + ACTIVE_MSISDN, CustomerResponse.class);
        BigDecimal expectedBalance = balanceBefore.add(eachRecharge.multiply(BigDecimal.valueOf(threads)));
        assertThat(balanceOf(after).balanceUsd()).isEqualByComparingTo(expectedBalance);
    }

    private static CustomerResponse.BalanceDto balanceOf(CustomerResponse customer) {
        return customer.lines().stream()
                .filter(line -> line.msisdn().equals(ACTIVE_MSISDN))
                .findFirst()
                .orElseThrow()
                .balance();
    }
}