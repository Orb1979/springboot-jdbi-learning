package com.example.jdbitest.model;

import java.math.BigDecimal;

/** A customer and the total of quantity times unit price over all their order lines. */
public record CustomerSpending(Customer customer, BigDecimal totalSpent) {
}
