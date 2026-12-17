package com.telco.recharge;

import com.telco.recharge.domain.Customer;
import com.telco.recharge.domain.CustomerProfile;
import com.telco.recharge.domain.CustomerStatus;
import com.telco.recharge.domain.LineBalance;
import com.telco.recharge.domain.RechargeResult;
import com.telco.recharge.domain.RechargeType;
import com.telco.recharge.domain.TransactionStatus;
import com.telco.recharge.domain.TransactionType;
import com.telco.recharge.domain.UsageSimulationResult;
import com.telco.recharge.repository.LineBalanceRepository;
import com.telco.recharge.repository.PhoneLineRepository;
import com.telco.recharge.repository.RateTariffRepository;
import com.telco.recharge.service.RechargeService;
import com.telco.recharge.service.UsageSimulationService;
import com.telco.recharge.web.dto.CustomerResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class TelcoRechargeIntegrationTest {

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        Path dbFile = Path.of("target/test-data/integration-test.db");
        registry.add("telco.database.path", () -> dbFile.toAbsolutePath().toString());
        registry.add("telco.database.pool-size", () -> "4");
    }

    @Autowired
    private RechargeService rechargeService;

    @Autowired
    private UsageSimulationService simulationService;

    @Autowired
    private PhoneLineRepository phoneLineRepository;

    @Autowired
    private LineBalanceRepository lineBalanceRepository;

    @Autowired
    private RateTariffRepository rateTariffRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String activeMsisdn;
    private String lineWithoutBalanceMsisdn;
    private long customerId;
    private long activeLineId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM usage_transactions");
        jdbcTemplate.execute("DELETE FROM recharge_operations");
        jdbcTemplate.execute("DELETE FROM line_balances");
        jdbcTemplate.execute("DELETE FROM phone_lines");
        jdbcTemplate.execute("DELETE FROM customers");
        jdbcTemplate.execute("DELETE FROM rate_tariffs");

        rateTariffRepository.insert(TransactionType.CALL_MIN, "min", new BigDecimal("0.50"), false);
        rateTariffRepository.insert(TransactionType.CALL_MIN, "min", new BigDecimal("0.15"), true);
        rateTariffRepository.insert(TransactionType.NAVIGATION_MB, "MB", new BigDecimal("0.02"), true);

        customerId = 1001L;
        activeLineId = 2001L;
        long lineWithoutBalanceId = 2002L;
        activeMsisdn = "50370001111";
        lineWithoutBalanceMsisdn = "50370005555";
        String now = Instant.now().toString();

        jdbcTemplate.update(
                "INSERT INTO customers (id, full_name, document_number, email, status, created_at) VALUES (?, ?, ?, ?, ?, ?)",
                customerId, "Ana Perez", "01234567-8", "ana@example.com", "ACTIVE", now);

        jdbcTemplate.update(
                "INSERT INTO phone_lines (id, customer_id, msisdn, line_status, is_primary, activated_at) VALUES (?, ?, ?, ?, ?, ?)",
                activeLineId, customerId, activeMsisdn, "ACTIVE", 1, now);

        jdbcTemplate.update(
                "INSERT INTO phone_lines (id, customer_id, msisdn, line_status, is_primary, activated_at) VALUES (?, ?, ?, ?, ?, ?)",
                lineWithoutBalanceId, customerId, lineWithoutBalanceMsisdn, "ACTIVE", 0, now);

        jdbcTemplate.update(
                "INSERT INTO line_balances (phone_line_id, balance_usd, data_mb, updated_at) VALUES (?, ?, ?, ?)",
                activeLineId, new BigDecimal("10.00"), 500L, now);
    }

    @Test
    void rechargesDataGbUsing1024MbPerGb() {
        RechargeResult result = rechargeService.recharge(activeMsisdn, RechargeType.DATA_GB, new BigDecimal("2"));

        assertBigDecimalEquals(new BigDecimal("2048"), result.convertedMb());
        assertEquals(2548L, result.dataMb());
        assertBigDecimalEquals(new BigDecimal("10.00"), result.balanceUsd());
    }

    @Test
    void simulatesNavigationConsumingPackageFirstAndBilledExcessWithActiveTariff() {
        UsageSimulationResult result = simulationService.simulate(
                activeMsisdn, TransactionType.NAVIGATION_MB, new BigDecimal("600"));

        assertEquals(TransactionStatus.COMPLETED, result.status());
        assertEquals(0L, result.dataMb());
        assertBigDecimalEquals(new BigDecimal("2.00"), result.chargedUsd());
        assertBigDecimalEquals(new BigDecimal("8.00"), result.balanceUsd());
    }

    @Test
    void recordsRejectedTransactionWithoutModifyingBalance() {
        UsageSimulationResult result = simulationService.simulate(
                activeMsisdn, TransactionType.CALL_MIN, new BigDecimal("100"));

        assertEquals(TransactionStatus.REJECTED, result.status());
        assertEquals("INSUFFICIENT_BALANCE", result.failureReason());
        assertNotEquals(0L, result.transactionId());

        LineBalance balanceAfter = lineBalanceRepository.findByPhoneLineId(activeLineId).orElseThrow();
        assertBigDecimalEquals(new BigDecimal("10.00"), balanceAfter.balanceUsd());
        assertEquals(500L, balanceAfter.dataMb());

        Integer rejectedCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM usage_transactions WHERE phone_line_id = ? AND status = 'REJECTED'",
                Integer.class, activeLineId);
        assertEquals(1, rejectedCount);
    }

    @Test
    void includesLineWithoutBalanceInCustomerProfileAndResponse() {
        Customer customer = new Customer(
                customerId, "Ana Perez", "01234567-8", "ana@example.com",
                CustomerStatus.ACTIVE, Instant.now());
        List<CustomerProfile.LineView> lines = phoneLineRepository.findLinesWithBalance(customerId);
        CustomerProfile profile = new CustomerProfile(customer, lines);

        CustomerResponse response = CustomerResponse.from(profile);

        assertEquals(2, response.lines().size());
        CustomerResponse.LineDto secondaryLine = response.lines().stream()
                .filter(l -> l.msisdn().equals(lineWithoutBalanceMsisdn))
                .findFirst()
                .orElseThrow();
        assertNull(secondaryLine.balance());
    }

    @Test
    void handlesConcurrentRechargesOnSqliteWithoutLockFailures() throws Exception {
        int threads = 6;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        List<Callable<RechargeResult>> tasks = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            tasks.add(() -> rechargeWithRetry(activeMsisdn, RechargeType.BALANCE_USD, new BigDecimal("1.00")));
        }

        List<Future<RechargeResult>> futures = executor.invokeAll(tasks);
        executor.shutdown();

        for (Future<RechargeResult> future : futures) {
            future.get();
        }

        LineBalance finalBalance = lineBalanceRepository.findByPhoneLineId(activeLineId).orElseThrow();
        assertTrue(finalBalance.balanceUsd().compareTo(new BigDecimal("16.00")) == 0);
    }

    private RechargeResult rechargeWithRetry(String msisdn, RechargeType type, BigDecimal amount) throws Exception {
        int maxAttempts = 10;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return rechargeService.recharge(msisdn, type, amount);
            } catch (UncategorizedSQLException ex) {
                if (attempt == maxAttempts || !isSqliteBusy(ex)) {
                    throw ex;
                }
                Thread.sleep(25L * attempt);
            }
        }
        throw new IllegalStateException("Unreachable retry loop");
    }

    private boolean isSqliteBusy(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && (message.contains("SQLITE_BUSY") || message.contains("database is locked"))) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private void assertBigDecimalEquals(BigDecimal expected, BigDecimal actual) {
        assertEquals(0, expected.compareTo(actual),
                () -> "Expected <" + expected + "> but was <" + actual + ">");
    }
}