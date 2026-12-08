package com.example.jdbitest.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Map;

import com.example.jdbitest.model.Customer;
import com.example.jdbitest.model.Order;
import com.example.jdbitest.model.OrderLine;
import com.example.jdbitest.model.Product;
import org.jdbi.v3.core.result.LinkedHashMapRowReducer;
import org.jdbi.v3.core.result.RowView;

/** Folds the joined rows, one per order line, back into orders. */
public class OrderReducer implements LinkedHashMapRowReducer<Long, Order> {

    @Override
    public void accumulate(Map<Long, Order> orders, RowView row) {
        Order order = orders.computeIfAbsent(row.getColumn("o_id", Long.class), id -> new Order(
                id,
                row.getColumn("o_placed_at", Instant.class),
                row.getRow(Customer.class),
                new ArrayList<>()));
        order.lines().add(new OrderLine(
                row.getRow(Product.class),
                row.getColumn("l_quantity", Integer.class),
                row.getColumn("l_unit_price", BigDecimal.class)));
    }
}
