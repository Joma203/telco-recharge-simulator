package com.telco.recharge;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Shared fixtures for the HTTP tests: the line of the first seeded customer. */
public abstract class AbstractApiTest extends AbstractApiIntegrationTest {

    protected static final String ACTIVE_MSISDN = "50370001111";

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        useFreshDatabase(registry, "api");
    }
}
