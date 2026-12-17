package com.telco.recharge.repository;

import com.telco.recharge.domain.CustomerProfile;
import com.telco.recharge.domain.LineBalance;
import com.telco.recharge.domain.LineStatus;
import com.telco.recharge.domain.PhoneLine;
import com.telco.recharge.support.Timestamps;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

@Repository
public class PhoneLineRepository {

    private static final int MONEY_SCALE = 2;

    private static final RowMapper<PhoneLine> LINE_MAPPER = (rs, rowNum) -> new PhoneLine(
            rs.getLong("id"),
            rs.getLong("customer_id"),
            rs.getString("msisdn"),
            LineStatus.valueOf(rs.getString("line_status")),
            rs.getInt("is_primary") == 1,
            Timestamps.parse(rs.getString("activated_at")));

    private static final RowMapper<CustomerProfile.LineView> LINE_VIEW_MAPPER = (rs, rowNum) -> {
        PhoneLine line = LINE_MAPPER.mapRow(rs, rowNum);
        Object balanceIdObj = rs.getObject("balance_id");
        LineBalance balance = null;
        if (balanceIdObj != null) {
            BigDecimal rawBalance = rs.getBigDecimal("balance_usd");
            BigDecimal normalizedBalance = rawBalance == null
                    ? BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
                    : rawBalance.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
            String updatedAtRaw = rs.getString("balance_updated_at");
            balance = new LineBalance(
                    ((Number) balanceIdObj).longValue(),
                    line.id(),
                    normalizedBalance,
                    rs.getLong("data_mb"),
                    updatedAtRaw == null ? null : Timestamps.parse(updatedAtRaw));
        }
        return new CustomerProfile.LineView(line, balance);
    };

    private final JdbcTemplate jdbcTemplate;

    public PhoneLineRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<PhoneLine> findByMsisdn(String msisdn) {
        List<PhoneLine> found = jdbcTemplate.query(
                "SELECT id, customer_id, msisdn, line_status, is_primary, activated_at "
                        + "FROM phone_lines WHERE msisdn = ?",
                LINE_MAPPER, msisdn);
        return found.stream().findFirst();
    }

    public Optional<PhoneLine> findById(long phoneLineId) {
        List<PhoneLine> found = jdbcTemplate.query(
                "SELECT id, customer_id, msisdn, line_status, is_primary, activated_at "
                        + "FROM phone_lines WHERE id = ?",
                LINE_MAPPER, phoneLineId);
        return found.stream().findFirst();
    }

    public List<CustomerProfile.LineView> findLinesWithBalance(long customerId) {
        return jdbcTemplate.query(
                "SELECT l.id, l.customer_id, l.msisdn, l.line_status, l.is_primary, l.activated_at, "
                        + "b.id AS balance_id, b.balance_usd, b.data_mb, b.updated_at AS balance_updated_at "
                        + "FROM phone_lines l "
                        + "LEFT JOIN line_balances b ON b.phone_line_id = l.id "
                        + "WHERE l.customer_id = ? "
                        + "ORDER BY l.is_primary DESC, l.id ASC",
                LINE_VIEW_MAPPER, customerId);
    }

    public List<PhoneLine> findByCustomerId(long customerId) {
        return jdbcTemplate.query(
                "SELECT id, customer_id, msisdn, line_status, is_primary, activated_at "
                        + "FROM phone_lines WHERE customer_id = ? ORDER BY id",
                LINE_MAPPER, customerId);
    }
}