package com.example.jdbitest.controller;

import java.math.BigDecimal;

import com.example.jdbitest.model.OrderLine;

public record OrderLineResponse(ProductResponse product, int quantity, BigDecimal unitPrice) {

    static OrderLineResponse from(OrderLine line) {
        return new OrderLineResponse(ProductResponse.from(line.product()), line.quantity(), line.unitPrice());
    }
}
