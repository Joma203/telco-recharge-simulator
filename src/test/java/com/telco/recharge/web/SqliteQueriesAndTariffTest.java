package com.telco.recharge.web;

import com.telco.recharge.AbstractApiTest;
import com.telco.recharge.domain.RateTariff;
import com.telco.recharge.domain.TransactionType;
import com.telco.recharge.repository.RateTariffRepository;
import com.telco.recharge.web.dto.CustomerResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class SqliteQueriesAndTariffTest extends AbstractApiTest {

    private static final String LINE_WITHOUT_INITIAL_BALANCE = "50370005555";

    @Autowired
    private RateTariffRepository rateTariffRepository;

    @Test
    void returnsLineEvenWhenInitialBalanceRowIsMissing() {
        CustomerResponse response = get("/api/customers?msisdn=" + LINE_WITHOUT_INITIAL_BALANCE, CustomerResponse.class);

        assertThat(response.lines())
                .anySatisfy(line -> assertThat(line.msisdn()).isEqualTo(LINE_WITHOUT_INITIAL_BALANCE));
    }

    @Test
    void selectsOnlyActiveTariffForTransactionType() {
        RateTariff activeTariff = rateTariffRepository.findByTransactionType(TransactionType.SMS);

        assertThat(activeTariff).isNotNull();
        assertThat(activeTariff.active()).isTrue();
        assertThat(activeTariff.costUsd()).isGreaterThan(BigDecimal.ZERO);
    }
}