package com.telco.recharge.repository;

import com.telco.recharge.domain.LineBalance;
import com.telco.recharge.support.Timestamps;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public class LineBalanceRepository {

    private static final RowMapper<LineBalance> ROW_MAPPER = (rs, rowNum) -> new LineBalance(
            rs.getLong("id"),
            rs.getLong("phone_line_id"),
            rs.getBigDecimal("balance_usd"),
            rs.getLong("data_mb"),
            Timestamps.parse(rs.getString("updated_at")));

    private final JdbcTemplate jdbcTemplate;

    public LineBalanceRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<LineBalance> findByPhoneLineId(long phoneLineId) {
        List<LineBalance> found = jdbcTemplate.query(
                "SELECT id, phone_line_id, balance_usd, data_mb, updated_at "
                        + "FROM line_balances WHERE phone_line_id = ?",
                ROW_MAPPER, phoneLineId);
        return found.stream().findFirst();
    }

    public int updateBalance(long phoneLineId, BigDecimal balanceUsd, long dataMb) {
        return jdbcTemplate.update(
                "UPDATE line_balances SET balance_usd = ?, data_mb = ?, updated_at = ? "
                        + "WHERE phone_line_id = ?",
                balanceUsd, dataMb, Timestamps.now(), phoneLineId);
    }

    public long insert(long phoneLineId, BigDecimal balanceUsd, long dataMb) {
        jdbcTemplate.update(
                "INSERT INTO line_balances (phone_line_id, balance_usd, data_mb, updated_at) "
                        + "VALUES (?, ?, ?, ?)",
                phoneLineId, balanceUsd, dataMb, Timestamps.now());
        return jdbcTemplate.queryForObject("SELECT last_insert_rowid()", Long.class);
    }
}
