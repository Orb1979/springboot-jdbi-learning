package com.example.jdbitest.repository;

import java.util.List;
import java.util.Optional;

import com.example.jdbitest.model.Customer;
import com.example.jdbitest.model.NewOrderLine;
import com.example.jdbitest.model.Order;
import com.example.jdbitest.model.Product;
import org.jdbi.v3.sqlobject.config.RegisterConstructorMapper;
import org.jdbi.v3.sqlobject.customizer.BindMethods;
import org.jdbi.v3.sqlobject.statement.SqlBatch;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.UseRowReducer;

public interface OrderRepository {

    // Inserting from a SELECT yields no row for an unknown customer, instead of a foreign key error.
    @SqlQuery("INSERT INTO orders (customer_id) SELECT id FROM customer WHERE id = :customerId RETURNING id")
    Optional<Long> insert(long customerId);

    // Copies the current price onto the line. A count of 0 means the product does not exist.
    @SqlBatch("""
            INSERT INTO order_line (order_id, product_id, quantity, unit_price)
            SELECT :orderId, id, :line.quantity, price FROM product WHERE id = :line.productId
            """)
    int[] insertLines(long orderId, @BindMethods("line") List<NewOrderLine> lines);

    // One row per order line; the prefixes tell the mappers which columns belong to which record.
    @SqlQuery("""
            SELECT o.id AS o_id, o.placed_at AS o_placed_at,
                   c.id AS c_id, c.name AS c_name, c.email AS c_email,
                   p.id AS p_id, p.name AS p_name, p.price AS p_price,
                   l.quantity AS l_quantity, l.unit_price AS l_unit_price
            FROM orders o
            JOIN customer c ON c.id = o.customer_id
            JOIN order_line l ON l.order_id = o.id
            JOIN product p ON p.id = l.product_id
            WHERE o.id = :id
            ORDER BY p.id
            """)
    @RegisterConstructorMapper(value = Customer.class, prefix = "c")
    @RegisterConstructorMapper(value = Product.class, prefix = "p")
    @UseRowReducer(OrderReducer.class)
    Optional<Order> findById(long id);
}
