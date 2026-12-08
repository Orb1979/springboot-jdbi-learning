package com.example.jdbitest.controller;

import com.example.jdbitest.model.NewOrderLine;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderLineRequest(@NotNull Long productId, @NotNull @Positive Integer quantity) {

    NewOrderLine toNewOrderLine() {
        return new NewOrderLine(productId, quantity);
    }
}
