package com.telco.recharge.service;

public class LineNotFoundException extends RuntimeException {

    public LineNotFoundException(String msisdn) {
        super("No phone line found for msisdn " + msisdn);
    }
}
