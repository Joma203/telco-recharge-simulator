package com.telco.recharge.domain;

import java.util.List;

/** A customer together with every line it owns and the balance of each line. */
public record CustomerProfile(Customer customer, List<LineView> lines) {

    public record LineView(PhoneLine line, LineBalance balance) {
    }
}
