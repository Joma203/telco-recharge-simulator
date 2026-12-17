package com.telco.recharge.web;

import com.telco.recharge.domain.Customer;
import com.telco.recharge.domain.CustomerProfile;
import com.telco.recharge.service.CustomerNotFoundException;
import com.telco.recharge.service.CustomerService;
import com.telco.recharge.web.dto.CustomerResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customers;

    public CustomerController(CustomerService customers) {
        this.customers = customers;
    }

    @GetMapping("/{customerId}")
    public CustomerResponse getCustomer(@PathVariable long customerId) {
        CustomerProfile profile = customers.getProfile(customerId);
        return CustomerResponse.from(profile);
    }

    @GetMapping
    public CustomerResponse search(@RequestParam(required = false) String documentNumber,
                                   @RequestParam(required = false) String msisdn) {
        if (documentNumber != null && !documentNumber.isBlank()) {
            Customer customer = customers.findByDocumentNumber(documentNumber)
                    .orElseThrow(() -> new CustomerNotFoundException(
                            "No customer found with document number " + documentNumber));
            return CustomerResponse.from(customers.getProfile(customer.id()));
        }
        if (msisdn != null && !msisdn.isBlank()) {
            Customer customer = customers.findByMsisdn(msisdn)
                    .orElseThrow(() -> new CustomerNotFoundException("No customer found for msisdn " + msisdn));
            return CustomerResponse.from(customers.getProfile(customer.id()));
        }
        throw new IllegalArgumentException("Provide either documentNumber or msisdn");
    }
}
