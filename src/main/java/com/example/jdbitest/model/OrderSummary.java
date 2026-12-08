package com.example.jdbitest.model;

import java.time.Instant;

/** An order and who placed it, without its lines. */
public record OrderSummary(long id, Instant placedAt, Customer customer) {
}
