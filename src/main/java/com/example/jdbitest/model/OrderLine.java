package com.example.jdbitest.model;

import java.math.BigDecimal;

public record OrderLine(Product product, int quantity, BigDecimal unitPrice) {
}
