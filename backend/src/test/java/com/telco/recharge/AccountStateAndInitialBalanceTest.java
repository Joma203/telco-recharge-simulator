package com.telco.recharge;

import com.telco.recharge.domain.LineBalance;
import com.telco.recharge.domain.RechargeResult;
import com.telco.recharge.domain.RechargeType;
import com.telco.recharge.domain.TransactionStatus;
import com.telco.recharge.domain.TransactionType;
import com.telco.recharge.domain.UsageSimulationResult;
import com.telco.recharge.repository.LineBalanceRepository;
import com.telco.recharge.service.OperationNotAllowedException;
import com.telco.recharge.service.RechargeService;
import com.telco.recharge.service.UsageSimulationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountStateAndInitialBalanceTest extends AbstractApiIntegrationTest {

    private static final String LINE_WITHOUT_BALANCE = "50370005555";
    private static final String TIMESTAMP = "2026-12-17T00:00:00Z";

    @Autowired
    private RechargeService rechargeService;

    @Autowired
    private UsageSimulationService usageSimulationService;

    @Autowired
    private LineBalanceRepository lineBalanceRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanUpTestRecords() {
        Long lineId = jdbcTemplate.queryForObject(
                "SELECT id FROM phone_lines WHERE msisdn = ?",
                Long.class,
                LINE_WITHOUT_BALANCE);
        if (lineId != null) {
            jdbcTemplate.update("DELETE FROM recharge_operations WHERE phone_line_id = ?", lineId);
            jdbcTemplate.update("DELETE FROM usage_transactions WHERE phone_line_id = ?", lineId);
            jdbcTemplate.update("DELETE FROM line_balances WHERE phone_line_id = ?", lineId);
        }
        jdbcTemplate.update("DELETE FROM recharge_operations WHERE phone_line_id IN (9901, 9902)");
        jdbcTemplate.update("DELETE FROM usage_transactions WHERE phone_line_id IN (9901, 9902)");
        jdbcTemplate.update("DELETE FROM line_balances WHERE phone_line_id IN (9901, 9902)");
        jdbcTemplate.update("DELETE FROM phone_lines WHERE id IN (9901, 9902)");
        jdbcTemplate.update("DELETE FROM customers WHERE id IN (9901, 9902)");
    }

    @Test
    void activeLineWithoutInitialBalanceCanBeRechargedAndCreatesBalanceRecord() {
        Long lineId = jdbcTemplate.queryForObject(
                "SELECT id FROM phone_lines WHERE msisdn = ?",
                Long.class,
                LINE_WITHOUT_BALANCE);
        jdbcTemplate.update("DELETE FROM line_balances WHERE phone_line_id = ?", lineId);

        assertTrue(lineBalanceRepository.findByPhoneLineId(lineId).isEmpty());

        RechargeResult result = rechargeService.recharge(
                LINE_WITHOUT_BALANCE,
                RechargeType.BALANCE_USD,
                new BigDecimal("10.00"));

        assertEquals(0, new BigDecimal("10.00").compareTo(result.balanceUsd()));
        assertEquals(0L, result.dataMb());

        Optional<LineBalance> persisted = lineBalanceRepository.findByPhoneLineId(lineId);
        assertTrue(persisted.isPresent());
        assertEquals(0, new BigDecimal("10.00").compareTo(persisted.get().balanceUsd()));
        assertEquals(0L, persisted.get().dataMb());
    }

    @Test
    void activeLineWithoutInitialBalanceRejectsUsageWithInsufficientBalance() {
        Long lineId = jdbcTemplate.queryForObject(
                "SELECT id FROM phone_lines WHERE msisdn = ?",
                Long.class,
                LINE_WITHOUT_BALANCE);
        jdbcTemplate.update("DELETE FROM line_balances WHERE phone_line_id = ?", lineId);

        UsageSimulationResult simulation = usageSimulationService.simulate(
                LINE_WITHOUT_BALANCE,
                TransactionType.CALL_MIN,
                new BigDecimal("5"));

        assertEquals(TransactionStatus.REJECTED, simulation.status());
        assertEquals("INSUFFICIENT_BALANCE", simulation.failureReason());
        assertEquals(0, BigDecimal.ZERO.compareTo(simulation.balanceUsd()));
        assertEquals(0L, simulation.dataMb());
    }

    @Test
    void suspendedLineCannotRechargeOrSimulateUsage() {
        String suspendedMsisdn = "50370009901";
        jdbcTemplate.update(
                "INSERT OR REPLACE INTO customers (id, full_name, document_number, status, created_at) "
                        + "VALUES (9901, 'Test Suspended', '00009901-0', 'ACTIVE', ?)",
                TIMESTAMP);
        jdbcTemplate.update(
                "INSERT OR REPLACE INTO phone_lines (id, customer_id, msisdn, line_status, is_primary, activated_at) "
                        + "VALUES (9901, 9901, ?, 'SUSPENDED', 0, ?)",
                suspendedMsisdn, TIMESTAMP);
        jdbcTemplate.update(
                "INSERT OR REPLACE INTO line_balances (phone_line_id, balance_usd, data_mb, updated_at) "
                        + "VALUES (9901, 20.00, 512, ?)",
                TIMESTAMP);

        assertThrows(OperationNotAllowedException.class, () ->
                rechargeService.recharge(suspendedMsisdn, RechargeType.BALANCE_USD, new BigDecimal("5.00")));

        assertThrows(OperationNotAllowedException.class, () ->
                usageSimulationService.simulate(suspendedMsisdn, TransactionType.SMS, new BigDecimal("2")));
    }

    @Test
    void blockedCustomerCannotRechargeOrSimulateUsage() {
        String blockedMsisdn = "50370009902";
        jdbcTemplate.update(
                "INSERT OR REPLACE INTO customers (id, full_name, document_number, status, created_at) "
                        + "VALUES (9902, 'Test Blocked', '00009902-0', 'BLOCKED', ?)",
                TIMESTAMP);
        jdbcTemplate.update(
                "INSERT OR REPLACE INTO phone_lines (id, customer_id, msisdn, line_status, is_primary, activated_at) "
                        + "VALUES (9902, 9902, ?, 'ACTIVE', 0, ?)",
                blockedMsisdn, TIMESTAMP);
        jdbcTemplate.update(
                "INSERT OR REPLACE INTO line_balances (phone_line_id, balance_usd, data_mb, updated_at) "
                        + "VALUES (9902, 20.00, 512, ?)",
                TIMESTAMP);

        assertThrows(OperationNotAllowedException.class, () ->
                rechargeService.recharge(blockedMsisdn, RechargeType.DATA_MB, new BigDecimal("256")));

        assertThrows(OperationNotAllowedException.class, () ->
                usageSimulationService.simulate(blockedMsisdn, TransactionType.NAVIGATION_MB, new BigDecimal("100")));
    }
}