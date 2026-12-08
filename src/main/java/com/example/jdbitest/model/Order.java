package com.example.jdbitest.model;

import java.time.Instant;
import java.util.List;

public record Order(long id, Instant placedAt, Customer customer, List<OrderLine> lines) {
}
