package com.telco.recharge.repository;

import com.telco.recharge.domain.Customer;
import com.telco.recharge.domain.CustomerStatus;
import com.telco.recharge.support.Timestamps;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class CustomerRepository {

    private static final RowMapper<Customer> ROW_MAPPER = (rs, rowNum) -> new Customer(
            rs.getLong("id"),
            rs.getString("full_name"),
            rs.getString("document_number"),
            rs.getString("email"),
            CustomerStatus.valueOf(rs.getString("status")),
            Timestamps.parse(rs.getString("created_at")));

    private final JdbcTemplate jdbcTemplate;

    public CustomerRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Customer> findById(long customerId) {
        List<Customer> found = jdbcTemplate.query(
                "SELECT id, full_name, document_number, email, status, created_at "
                        + "FROM customers WHERE id = ?",
                ROW_MAPPER, customerId);
        return found.stream().findFirst();
    }

    public Optional<Customer> findByDocumentNumber(String documentNumber) {
        List<Customer> found = jdbcTemplate.query(
                "SELECT id, full_name, document_number, email, status, created_at "
                        + "FROM customers WHERE document_number = ?",
                ROW_MAPPER, documentNumber);
        return found.stream().findFirst();
    }

    public Optional<Customer> findByMsisdn(String msisdn) {
        List<Customer> found = jdbcTemplate.query(
                "SELECT c.id, c.full_name, c.document_number, c.email, c.status, c.created_at "
                        + "FROM customers c "
                        + "JOIN phone_lines l ON l.customer_id = c.id "
                        + "WHERE l.msisdn = ?",
                ROW_MAPPER, msisdn);
        return found.stream().findFirst();
    }
}
