package com.example.jdbitest.model;

import java.time.Instant;

import org.jdbi.v3.core.mapper.Nested;

/** An order and who placed it, without its lines. */
public record OrderSummary(long id, Instant placedAt, @Nested("c") Customer customer) {
}
