package com.example.jdbitest.controller;

import java.util.List;

import com.example.jdbitest.model.NewOrderLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** The new lines of an existing order. The customer is deliberately absent: it cannot change. */
public record OrderLinesRequest(@NotEmpty List<@NotNull @Valid OrderLineRequest> lines) {

    @AssertTrue(message = "a product may appear only once")
    boolean isEachProductListedOnce() {
        return OrderLineRequest.hasDistinctProducts(lines);
    }

    List<NewOrderLine> toNewOrderLines() {
        return OrderLineRequest.toNewOrderLines(lines);
    }
}
