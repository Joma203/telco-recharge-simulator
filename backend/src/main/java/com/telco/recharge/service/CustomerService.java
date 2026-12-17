package com.telco.recharge.service;

import com.telco.recharge.domain.Customer;
import com.telco.recharge.domain.CustomerProfile;
import com.telco.recharge.repository.CustomerRepository;
import com.telco.recharge.repository.PhoneLineRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CustomerService {

    private final CustomerRepository customers;
    private final PhoneLineRepository lines;

    public CustomerService(CustomerRepository customers, PhoneLineRepository lines) {
        this.customers = customers;
        this.lines = lines;
    }

    public CustomerProfile getProfile(long customerId) {
        Customer customer = customers.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException("No customer found with id " + customerId));
        List<CustomerProfile.LineView> lineViews = lines.findLinesWithBalance(customerId);
        return new CustomerProfile(customer, lineViews);
    }

    public Optional<Customer> findByDocumentNumber(String documentNumber) {
        return customers.findByDocumentNumber(documentNumber);
    }

    public Optional<Customer> findByMsisdn(String msisdn) {
        return customers.findByMsisdn(msisdn);
    }
}
