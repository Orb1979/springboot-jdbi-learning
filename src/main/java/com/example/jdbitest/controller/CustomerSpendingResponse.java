package com.example.jdbitest.controller;

import java.math.BigDecimal;

import com.example.jdbitest.model.CustomerSpending;

public record CustomerSpendingResponse(CustomerResponse customer, BigDecimal totalSpent) {

    static CustomerSpendingResponse from(CustomerSpending spending) {
        return new CustomerSpendingResponse(CustomerResponse.from(spending.customer()), spending.totalSpent());
    }
}
