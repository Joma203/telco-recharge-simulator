package com.telco.recharge.repository;

import com.telco.recharge.domain.RechargeType;
import com.telco.recharge.support.Timestamps;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public class RechargeOperationRepository {

    public record RechargeRow(
            long id,
            String msisdn,
            RechargeType rechargeType,
            BigDecimal amountInput,
            BigDecimal convertedUsd,
            BigDecimal convertedMb,
            String createdAt) {
    }

    private static final RowMapper<RechargeRow> ROW_MAPPER = (rs, rowNum) -> new RechargeRow(
            rs.getLong("id"),
            rs.getString("msisdn"),
            RechargeType.valueOf(rs.getString("recharge_type")),
            rs.getBigDecimal("amount_input"),
            rs.getBigDecimal("converted_usd"),
            rs.getBigDecimal("converted_mb"),
            rs.getString("created_at"));

    private final JdbcTemplate jdbcTemplate;

    public RechargeOperationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long insert(
            long phoneLineId,
            RechargeType rechargeType,
            BigDecimal amountInput,
            BigDecimal convertedUsd,
            BigDecimal convertedMb) {
        jdbcTemplate.update(
                "INSERT INTO recharge_operations "
                        + "(phone_line_id, recharge_type, amount_input, converted_usd, converted_mb, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                phoneLineId, rechargeType.name(), amountInput, convertedUsd, convertedMb, Timestamps.now());
        return jdbcTemplate.queryForObject("SELECT last_insert_rowid()", Long.class);
    }

    public List<RechargeRow> findByMsisdn(String msisdn) {
        return jdbcTemplate.query(
                "SELECT r.id, l.msisdn, r.recharge_type, r.amount_input, r.converted_usd, "
                        + "r.converted_mb, r.created_at "
                        + "FROM recharge_operations r "
                        + "JOIN phone_lines l ON l.id = r.phone_line_id "
                        + "WHERE l.msisdn = ? ORDER BY r.id",
                ROW_MAPPER, msisdn);
    }
}
