package com.example.jdbitest.controller;

import java.util.List;
import java.util.Objects;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record OrderRequest(
        @NotNull Long customerId,
        @NotEmpty List<@NotNull @Valid OrderLineRequest> lines) {

    @AssertTrue(message = "a product may appear only once")
    boolean isEachProductListedOnce() {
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
}
