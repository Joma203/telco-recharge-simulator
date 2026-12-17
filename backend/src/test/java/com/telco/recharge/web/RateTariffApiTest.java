package com.telco.recharge.web;

import com.telco.recharge.AbstractApiTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RateTariffApiTest extends AbstractApiTest {

    @Test
    void listsTheConfiguredTariffs() {
        Object[] tariffs = get("/api/tariffs", Object[].class);

        assertThat(tariffs).isNotEmpty();
    }
}
