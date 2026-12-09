package com.example.jdbitest.repository;

import java.util.List;
import java.util.Optional;

import com.example.jdbitest.model.Customer;
import com.example.jdbitest.model.CustomerSpending;
import com.example.jdbitest.model.NewOrderLine;
import com.example.jdbitest.model.Order;
import com.example.jdbitest.model.OrderSummary;
import com.example.jdbitest.model.Product;
import org.jdbi.v3.core.mapper.reflect.ConstructorMapper;
import org.jdbi.v3.sqlobject.SqlObject;
import org.jdbi.v3.sqlobject.config.RegisterConstructorMapper;
import org.jdbi.v3.sqlobject.customizer.BindList;
import org.jdbi.v3.sqlobject.customizer.BindMethods;
import org.jdbi.v3.sqlobject.statement.SqlBatch;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;
import org.jdbi.v3.sqlobject.statement.UseRowReducer;

public interface OrderRepository extends SqlObject {

    // One row per order line; the prefixes tell the mappers which columns belong to which record.
    String SELECT_ORDERS = """
            SELECT o.id AS o_id, o.placed_at AS o_placed_at,
                   c.id AS c_id, c.name AS c_name, c.email AS c_email,
                   p.id AS p_id, p.name AS p_name, p.price AS p_price,
                   l.quantity AS l_quantity, l.unit_price AS l_unit_price
            FROM orders o
            JOIN customer c ON c.id = o.customer_id
            JOIN order_line l ON l.order_id = o.id
            JOIN product p ON p.id = l.product_id
            """;

    // Inserting from a SELECT yields no row for an unknown customer, instead of a foreign key error.
    @SqlQuery("INSERT INTO orders (customer_id) SELECT id FROM customer WHERE id = :customerId RETURNING id")
    Optional<Long> insert(long customerId);

    // Locking the row serialises concurrent changes to one order.
    @SqlQuery("SELECT id FROM orders WHERE id = :id FOR UPDATE")
    Optional<Long> lock(long id);

    // A new line copies the current price; an existing line changes quantity only, so it keeps its price.
    // A count of 0 means the product does not exist.
    @SqlBatch("""
            INSERT INTO order_line (order_id, product_id, quantity, unit_price)
            SELECT :orderId, id, :line.quantity, price FROM product WHERE id = :line.productId
            ON CONFLICT (order_id, product_id) DO UPDATE SET quantity = EXCLUDED.quantity
            """)
    int[] saveLines(long orderId, @BindMethods("line") List<NewOrderLine> lines);

    @SqlUpdate("DELETE FROM order_line WHERE order_id = :orderId AND product_id NOT IN (<productIds>)")
    void deleteLinesExcept(long orderId, @BindList("productIds") List<Long> productIds);

    @SqlUpdate("DELETE FROM order_line WHERE order_id = :orderId")
    void deleteLines(long orderId);

    @SqlUpdate("DELETE FROM orders WHERE id = :id")
    void delete(long id);

    @SqlQuery(SELECT_ORDERS + "WHERE o.id = :id ORDER BY p.id")
    @RegisterConstructorMapper(value = Customer.class, prefix = "c")
    @RegisterConstructorMapper(value = Product.class, prefix = "p")
    @UseRowReducer(OrderReducer.class)
    Optional<Order> findById(long id);

    // Exercise 1 (see README): replace this method with your own join.
    default List<Order> findByCustomerId(long customerId) {
        throw new UnsupportedOperationException("Exercise 1 is not solved yet");
    }

    // Exercise 2 (see README): replace this method with your own join.
    default List<OrderSummary> findByProductId(long productId) {
        throw new UnsupportedOperationException("Exercise 2 is not solved yet");
    }

    // Exercise 3 (see README): replace this method with your own join.
    default List<CustomerSpending> findCustomerSpending() {
        throw new UnsupportedOperationException("Exercise 3 is not solved yet");
    }

    // Exercise 4 (see README): replace this method with your own query.
    default List<Product> findUnorderedProducts() {
        throw new UnsupportedOperationException("Exercise 4 is not solved yet");
    }

    // Deliberately uses the fluent API, so it can be compared with the annotated findById.
    default List<Order> findAll() {
        return getHandle().createQuery(SELECT_ORDERS + "ORDER BY o.id, p.id")
                .registerRowMapper(ConstructorMapper.factory(Customer.class, "c"))
                .registerRowMapper(ConstructorMapper.factory(Product.class, "p"))
                .reduceRows(new OrderReducer())
                .toList();
    }
}
