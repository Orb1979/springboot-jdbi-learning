package com.example.jdbitest.controller;

import java.time.Instant;

import com.example.jdbitest.model.OrderSummary;

public record OrderSummaryResponse(long id, Instant placedAt, CustomerResponse customer) {

    static OrderSummaryResponse from(OrderSummary order) {
        return new OrderSummaryResponse(order.id(), order.placedAt(), CustomerResponse.from(order.customer()));
    }
}
