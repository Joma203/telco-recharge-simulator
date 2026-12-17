package com.telco.recharge.web;

import com.telco.recharge.AbstractApiTest;
import com.telco.recharge.web.dto.CustomerResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationAndNullHandlingTest extends AbstractApiTest {

    private static final String LINE_WITHOUT_INITIAL_BALANCE = "50370005555";

    @Test
    void rejectsZeroOrNegativeRechargeAmount() {
        HttpClientErrorException ex = assertThrows(HttpClientErrorException.class, () ->
                post(
                        "/api/lines/" + ACTIVE_MSISDN + "/recharges",
                        Map.of("rechargeType", "BALANCE_USD", "amountInput", 0),
                        Object.class
                )
        );

        assertThat(ex.getStatusCode()).isIn(HttpStatus.BAD_REQUEST, HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test
    void handlesLineWithNullBalanceGracefullyInCustomerResponse() {
        CustomerResponse customer = get("/api/customers?msisdn=" + LINE_WITHOUT_INITIAL_BALANCE, CustomerResponse.class);

        assertThat(customer.lines())
                .filteredOn(line -> line.msisdn().equals(LINE_WITHOUT_INITIAL_BALANCE))
                .singleElement()
                .satisfies(line -> assertThat(line.balance()).isNull());
    }
}