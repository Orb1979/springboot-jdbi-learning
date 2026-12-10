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

    // Get all order lines from Orders, with associated customers and products
    String SELECT_ORDERS = """
            SELECT o.id AS o_id,
                   o.placed_at AS o_placed_at,
                   c.id AS c_id,
                   c.name AS c_name,
                   c.email AS c_email,
                   p.id AS p_id,
                   p.name AS p_name,
                   p.price AS p_price,
                   l.quantity AS l_quantity,
                   l.unit_price AS l_unit_price
            FROM orders o
            JOIN customer c ON c.id = o.customer_id
            JOIN order_line l ON l.order_id = o.id
            JOIN product p ON p.id = l.product_id
            """;

    // Inserting from a SELECT yields no row for an unknown customer, instead of a foreign key error.
    @SqlQuery("INSERT INTO orders (customer_id) SELECT id FROM customer WHERE id = :customerId RETURNING id")
    Optional<Long> insert(long customerId);

    // Locking the row serializes concurrent changes to one order.
    @SqlQuery("SELECT id FROM orders WHERE id = :id FOR UPDATE")
    Optional<Long> lock(long id);

    // @SqlBatch runs the statement once for each item in the List and sends them all to the database as one batch.
    // @BindMethods("line") gives the current item the name line inside the SQL.
    // returns int[], holds one row count per item. A count of 0 means that product id didn't exist
    // A new line copies the current price
    // An existing line changes quantity only, so it keeps its price. (ON CONFLICT rule)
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

    // Get an order by order id, sorted by product id
    @SqlQuery(SELECT_ORDERS + "WHERE o.id = :id ORDER BY p.id")
    @RegisterConstructorMapper(value = Customer.class, prefix = "c")
    @RegisterConstructorMapper(value = Product.class, prefix = "p")
    @UseRowReducer(OrderReducer.class)
    Optional<Order> findById(long id);

    // Get all orders by customer id, sorted by Order id, and then product line id
    @SqlQuery(SELECT_ORDERS + "WHERE c.id = :customerId ORDER BY o.id, p.id")
    @RegisterConstructorMapper(value = Customer.class, prefix = "c")
    @RegisterConstructorMapper(value = Product.class, prefix = "p")
    @UseRowReducer(OrderReducer.class)
    List<Order> findByCustomerId(long customerId);

    // Get all orders by a product id, with the customer info
    // A product that was never ordered gives [].
    @SqlQuery("""
          SELECT DISTINCT o.id AS id, o.placed_at AS placed_at,
          c.id AS c_id, c.name AS c_name, c.email AS c_email
          FROM orders o
          JOIN customer c ON c.id = o.customer_id
          JOIN order_line l ON l.order_id = o.id
          WHERE l.product_id = :productId
          ORDER BY o.id
          """)
    @RegisterConstructorMapper(OrderSummary.class)
    List<OrderSummary> findByProductId(long productId);

    // Get all spending for each customer
    // COALESCE(..., 0) turns NULL into 0. A customer with no lines gets NULL from SUM
    // customers with no Orders or orderLines should still be displayed with total spent 0 (Left join)
    @SqlQuery(""" 
        SELECT c.id AS c_id,
               c.name AS c_name,
               c.email AS c_email,
               COALESCE(SUM(l.quantity * l.unit_price), 0) AS totalSpent
        FROM customer c
        LEFT JOIN orders o ON o.customer_id = c.id
        LEFT JOIN order_line l ON l.order_id = o.id
        GROUP BY c.id
        ORDER BY c.id
        """)
    @RegisterConstructorMapper(CustomerSpending.class)
    List<CustomerSpending> findCustomerSpending();


        //     //LEFT JOIN orders o ON o.product_id = p.id

    // Products that have never been ordered - findUnorderedProducts, behind GET /products/unordered.
    // Return the products sorted by id, or [] if every product has been ordered. This is an anti-join
    @SqlQuery("""
        SELECT p.id, p.name, p.price
        FROM product p
        LEFT JOIN order_line l ON l.product_id = p.id
        WHERE NOT EXISTS (SELECT 1 FROM order_line l WHERE l.product_id = p.id)
        order by p.id
        """)
    @RegisterConstructorMapper(Product.class)
    List<Product> findUnorderedProducts();

    // Deliberately uses the fluent API, so it can be compared with the annotated findById.
    // It is a default method because Jdbi generates only annotated methods;
    // a hand-written body like this one must be default, and it reaches the database through
    // getHandle() from SqlObject.
    default List<Order> findAll() {
        return getHandle().createQuery(SELECT_ORDERS + "ORDER BY o.id, p.id")
                .registerRowMapper(ConstructorMapper.factory(Customer.class, "c"))
                .registerRowMapper(ConstructorMapper.factory(Product.class, "p"))
                .reduceRows(new OrderReducer())
                .toList();
    }
}
