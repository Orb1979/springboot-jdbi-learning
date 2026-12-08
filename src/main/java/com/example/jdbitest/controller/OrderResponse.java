package com.example.jdbitest.controller;

import java.time.Instant;
import java.util.List;

import com.example.jdbitest.model.Order;

public record OrderResponse(long id, Instant placedAt, CustomerResponse customer, List<OrderLineResponse> lines) {

    static OrderResponse from(Order order) {
        return new OrderResponse(
                order.id(),
                order.placedAt(),
                CustomerResponse.from(order.customer()),
                order.lines().stream().map(OrderLineResponse::from).toList());
    }
}
