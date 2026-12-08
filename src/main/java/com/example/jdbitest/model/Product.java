package com.example.jdbitest.model;

import java.math.BigDecimal;

public record Product(long id, String name, BigDecimal price) {
}
