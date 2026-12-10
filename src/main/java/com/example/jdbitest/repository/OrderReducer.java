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

/**
 * Folds the joined rows, one per order line, back into orders.
 *
 * <p>The order query joins orders to their lines, so an order with three lines comes back as three
 * rows that repeat the same order and customer columns. A plain row mapper would turn that into
 * three {@code Order}s. Jdbi instead passes every row to {@link #accumulate}, which creates the
 * {@code Order} on the first row for an id and adds one {@code OrderLine} per row. The result is
 * one {@code Order} holding all its lines.
 *
 *  Customer and Product will need registered row mappers (they are read with row.getRow() in the OrderReducer)
 */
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


/*
computeIfAbsent(key, function) is a Map method that means "get the value for this key, creating it first if it isn't there":
- Key already in the map: it returns the existing value, and the function isn't called.
- Key missing: it calls the function with the key, stores the result in the map under that key, and returns it.

Without it, you'd write:
Order order = orders.get(id);
if (order == null) {
    order = new Order(id, ...);
    orders.put(id, order);
}

o_id | o_placed_at | c_id | c_name         | p_id | p_name       | l_quantity | l_unit_price
-----+-------------+------+----------------+------+--------------+------------+-------------
  1  | 2026-01-05  |  1   | Grace Hopper   |  1   | Notebook     |     3      |    4.00
  1  | 2026-01-05  |  1   | Grace Hopper   |  2   | Fountain pen |     1      |   32.00
  2  | 2026-02-11  |  1   | Grace Hopper   |  3   | Desk lamp    |     1      |   45.00

orders (LinkedHashMap<Long, Order>)
1L → Order(id=1, placedAt=2026-01-05, customer=Grace Hopper)
      lines = ArrayList [
        OrderLine(product=Notebook,     quantity=3, unitPrice=4.00),
        OrderLine(product=Fountain pen, quantity=1, unitPrice=32.00)
      ]
2L → Order(id=2, placedAt=2026-02-11, customer=Grace Hopper)
      lines = ArrayList [
        OrderLine(product=Desk lamp,    quantity=1, unitPrice=45.00)
      ]
*/