-- Sample data for the join exercises. Edsger has no orders and the monitor is never ordered.
-- ON CONFLICT keeps the migration from failing on a database that already holds one of these.
INSERT INTO customer (name, email)
VALUES ('Grace Hopper', 'grace@example.com'),
       ('Barbara Liskov', 'barbara@example.com'),
       ('Edsger Dijkstra', 'edsger@example.com')
ON CONFLICT DO NOTHING;

INSERT INTO product (name, price)
VALUES ('Notebook', 4.50),
       ('Fountain pen', 32.00),
       ('Desk lamp', 45.00),
       ('Monitor', 229.00)
ON CONFLICT DO NOTHING;

WITH sample_line (email, placed_at, product_name, quantity, unit_price) AS (
    VALUES ('grace@example.com', TIMESTAMPTZ '2026-01-05 09:00Z', 'notebook', 3, 4.00),
           ('grace@example.com', TIMESTAMPTZ '2026-01-05 09:00Z', 'fountain pen', 1, 32.00),
           ('grace@example.com', TIMESTAMPTZ '2026-02-11 14:30Z', 'desk lamp', 1, 45.00),
           ('barbara@example.com', TIMESTAMPTZ '2026-03-02 11:15Z', 'notebook', 10, 4.50)
),
new_order AS (
    INSERT INTO orders (customer_id, placed_at)
    SELECT DISTINCT c.id, s.placed_at
    FROM sample_line s
    JOIN customer c ON lower(c.email) = s.email
    RETURNING id, placed_at
)
INSERT INTO order_line (order_id, product_id, quantity, unit_price)
SELECT o.id, p.id, s.quantity, s.unit_price
FROM sample_line s
JOIN new_order o ON o.placed_at = s.placed_at
JOIN product p ON lower(p.name) = s.product_name;
