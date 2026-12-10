package com.example.jdbitest.model;

import org.jdbi.v3.core.mapper.Nested;

import java.math.BigDecimal;

/** A customer and the total of quantity times unit price over all their order lines. */
public record CustomerSpending(@Nested("c") Customer customer, BigDecimal totalSpent) {
}
