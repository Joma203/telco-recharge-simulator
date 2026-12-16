package com.telco.recharge.repository;

import com.telco.recharge.domain.RateTariff;
import com.telco.recharge.domain.TransactionType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

@Repository
public class RateTariffRepository {

    private static final int TARIFF_SCALE = 4;

    private static final RowMapper<RateTariff> ROW_MAPPER = (rs, rowNum) -> {
        BigDecimal rawCost = rs.getBigDecimal("cost_usd");
        BigDecimal normalizedCost = rawCost == null
                ? BigDecimal.ZERO.setScale(TARIFF_SCALE, RoundingMode.HALF_UP)
                : rawCost.setScale(TARIFF_SCALE, RoundingMode.HALF_UP).stripTrailingZeros();
        return new RateTariff(
                rs.getLong("id"),
                TransactionType.valueOf(rs.getString("transaction_type")),
                rs.getString("unit_label"),
                normalizedCost,
                rs.getInt("active") == 1);
    };

    private final JdbcTemplate jdbcTemplate;

    public RateTariffRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<RateTariff> findActiveByTransactionType(TransactionType transactionType) {
        List<RateTariff> found = jdbcTemplate.query(
                "SELECT id, transaction_type, unit_label, cost_usd, active FROM rate_tariffs "
                        + "WHERE transaction_type = ? AND active = 1 ORDER BY id DESC",
                ROW_MAPPER, transactionType.name());
        return found.stream().findFirst();
    }

    public RateTariff findByTransactionType(TransactionType transactionType) {
        return findActiveByTransactionType(transactionType).orElse(null);
    }

    public List<RateTariff> findAll() {
        return jdbcTemplate.query(
                "SELECT id, transaction_type, unit_label, cost_usd, active FROM rate_tariffs ORDER BY id",
                ROW_MAPPER);
    }

    public int insert(TransactionType transactionType, String unitLabel, BigDecimal costUsd, boolean active) {
        return jdbcTemplate.update(
                "INSERT INTO rate_tariffs (transaction_type, unit_label, cost_usd, active) VALUES (?, ?, ?, ?)",
                transactionType.name(), unitLabel, costUsd, active ? 1 : 0);
    }
}