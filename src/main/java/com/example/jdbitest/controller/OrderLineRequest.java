package com.example.jdbitest.controller;

import java.util.List;
import java.util.Objects;

import com.example.jdbitest.model.NewOrderLine;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderLineRequest(@NotNull Long productId, @NotNull @Positive Integer quantity) {

    // Missing lists, lines and ids are left to their own constraints.
    static boolean hasDistinctProducts(List<OrderLineRequest> lines) {
        if (lines == null) {
            return true;
        }
        List<Long> productIds = lines.stream()
                .filter(Objects::nonNull)
                .map(OrderLineRequest::productId)
                .filter(Objects::nonNull)
                .toList();
        return productIds.stream().distinct().count() == productIds.size();
    }

    static List<NewOrderLine> toNewOrderLines(List<OrderLineRequest> lines) {
        return lines.stream()
                .map(line -> new NewOrderLine(line.productId(), line.quantity()))
                .toList();
    }
}
