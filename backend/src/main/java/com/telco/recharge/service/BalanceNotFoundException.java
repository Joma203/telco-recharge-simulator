package com.telco.recharge.service;

public class BalanceNotFoundException extends RuntimeException {

    public BalanceNotFoundException(String msisdn) {
        super("No balance record found for msisdn " + msisdn);
    }
}
