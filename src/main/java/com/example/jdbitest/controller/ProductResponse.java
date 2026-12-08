package com.example.jdbitest.controller;

import java.math.BigDecimal;

import com.example.jdbitest.model.Product;

public record ProductResponse(long id, String name, BigDecimal price) {

    static ProductResponse from(Product product) {
        return new ProductResponse(product.id(), product.name(), product.price());
    }
}
