package com.telco.recharge.web;

import com.telco.recharge.AbstractApiTest;
import com.telco.recharge.web.dto.CustomerResponse;
import com.telco.recharge.web.dto.RechargeResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RechargeApiTest extends AbstractApiTest {

    @Test
    void addsDataInMegabytes() {
        CustomerResponse before = get("/api/customers?msisdn=" + ACTIVE_MSISDN, CustomerResponse.class);
        long dataBefore = balanceOf(before).dataMb();

        RechargeResponse response = post("/api/lines/" + ACTIVE_MSISDN + "/recharges",
                Map.of("rechargeType", "DATA_MB", "amountInput", 500),
                RechargeResponse.class);

        assertThat(response.operationId()).isPositive();
        assertThat(response.rechargeType()).isEqualTo("DATA_MB");
        assertThat(response.dataMb()).isEqualTo(dataBefore + 500);
        assertThat(response.amountInput()).isEqualByComparingTo(new BigDecimal("500"));
    }

    @Test
    void addsBalanceInUsd() {
        CustomerResponse before = get("/api/customers?msisdn=" + ACTIVE_MSISDN, CustomerResponse.class);
        BigDecimal balanceBefore = balanceOf(before).balanceUsd();

        RechargeResponse response = post("/api/lines/" + ACTIVE_MSISDN + "/recharges",
                Map.of("rechargeType", "BALANCE_USD", "amountInput", 3.25),
                RechargeResponse.class);

        assertThat(response.convertedUsd()).isEqualByComparingTo("3.25");
        assertThat(response.balanceUsd()).isEqualByComparingTo(balanceBefore.add(new BigDecimal("3.25")));
    }

    @Test
    void recordsEveryRechargeInTheHistory() {
        int before = get("/api/lines/" + ACTIVE_MSISDN + "/recharges", Object[].class).length;

        post("/api/lines/" + ACTIVE_MSISDN + "/recharges",
                Map.of("rechargeType", "BALANCE_USD", "amountInput", 1), RechargeResponse.class);

        Object[] after = get("/api/lines/" + ACTIVE_MSISDN + "/recharges", Object[].class);

        assertThat(after).hasSize(before + 1);
    }

    private static CustomerResponse.BalanceDto balanceOf(CustomerResponse customer) {
        return customer.lines().stream()
                .filter(line -> line.msisdn().equals(ACTIVE_MSISDN))
                .findFirst()
                .orElseThrow()
                .balance();
    }
}
