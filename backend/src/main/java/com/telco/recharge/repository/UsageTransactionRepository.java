package com.telco.recharge.repository;

import com.telco.recharge.domain.TransactionStatus;
import com.telco.recharge.domain.TransactionType;
import com.telco.recharge.support.Timestamps;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public class UsageTransactionRepository {

    public record UsageRow(
            long id,
            String msisdn,
            TransactionType transactionType,
            BigDecimal quantity,
            BigDecimal chargedUsd,
            BigDecimal dataMbConsumed,
            TransactionStatus status,
            String failureReason,
            String createdAt) {
    }

    private static final RowMapper<UsageRow> ROW_MAPPER = (rs, rowNum) -> new UsageRow(
            rs.getLong("id"),
            rs.getString("msisdn"),
            TransactionType.valueOf(rs.getString("transaction_type")),
            rs.getBigDecimal("quantity"),
            rs.getBigDecimal("charged_usd"),
            rs.getBigDecimal("data_mb_consumed"),
            TransactionStatus.valueOf(rs.getString("status")),
            rs.getString("failure_reason"),
            rs.getString("created_at"));

    private final JdbcTemplate jdbcTemplate;

    public UsageTransactionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long insert(
            long phoneLineId,
            TransactionType transactionType,
            BigDecimal quantity,
            BigDecimal chargedUsd,
            BigDecimal dataMbConsumed,
            TransactionStatus status,
            String failureReason) {
        jdbcTemplate.update(
                "INSERT INTO usage_transactions "
                        + "(phone_line_id, transaction_type, quantity, charged_usd, data_mb_consumed, "
                        + "status, failure_reason, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                phoneLineId, transactionType.name(), quantity, chargedUsd, dataMbConsumed,
                status.name(), failureReason, Timestamps.now());
        return jdbcTemplate.queryForObject("SELECT last_insert_rowid()", Long.class);
    }

    public List<UsageRow> findByMsisdn(String msisdn) {
        return jdbcTemplate.query(
                "SELECT t.id, l.msisdn, t.transaction_type, t.quantity, t.charged_usd, "
                        + "t.data_mb_consumed, t.status, t.failure_reason, t.created_at "
                        + "FROM usage_transactions t "
                        + "JOIN phone_lines l ON l.id = t.phone_line_id "
                        + "WHERE l.msisdn = ? ORDER BY t.id",
                ROW_MAPPER, msisdn);
    }
}
