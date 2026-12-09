# jdbi-test

A REST API for learning to write joins with JDBI. Domain terms are in `GLOSSARY.md`.

Java 21, Spring Boot, JDBI (SQL Object API), Flyway and PostgreSQL.

## Run

You need JDK 21 and Docker.

```sh
docker compose up -d --wait
./mvnw spring-boot:run
```

Flyway applies the migrations on startup. The API listens on http://localhost:8080.

The database defaults are for local development only. Set `DB_USERNAME`, `DB_PASSWORD` or
`DB_PORT` (default `5432`) for both commands to override them. The username and password are
applied only when the database volume is first created.

## API

| Method   | Path                     | Success          |
|----------|--------------------------|------------------|
| `POST`   | `/customers`             | `201` + Location |
| `GET`    | `/customers`             | `200`            |
| `GET`    | `/customers/spending`    | `200`            |
| `GET`    | `/customers/{id}`        | `200`            |
| `GET`    | `/customers/{id}/orders` | `200`            |
| `PUT`    | `/customers/{id}`        | `200`            |
| `DELETE` | `/customers/{id}`        | `204`            |
| `POST`   | `/products`              | `201` + Location |
| `GET`    | `/products`              | `200`            |
| `GET`    | `/products/unordered`    | `200`            |
| `GET`    | `/products/{id}`         | `200`            |
| `GET`    | `/products/{id}/orders`  | `200`            |
| `PUT`    | `/products/{id}`         | `200`            |
| `DELETE` | `/products/{id}`         | `204`            |
| `POST`   | `/orders`                | `201` + Location |
| `GET`    | `/orders`                | `200`            |
| `GET`    | `/orders/{id}`           | `200`            |
| `PUT`    | `/orders/{id}`           | `200`            |
| `DELETE` | `/orders/{id}`           | `204`            |

```sh
curl -i localhost:8080/customers -H 'Content-Type: application/json' \
  -d '{"name": "Ada Lovelace", "email": "ada@example.com"}'
```

A customer has a `name` and an `email`; a product has a `name` and a `price` (zero or more, at most
two decimals). All fields are required. Leading and trailing whitespace is trimmed from text fields. Customer emails and product names are unique, ignoring case
(`409` on a duplicate).

An order needs a `customerId` and at least one line, each with a `productId` and a positive
`quantity`. A product may appear only once per order, and an unknown customer or product gives `422`.
Each line keeps the product's price at the time of ordering as `unitPrice`.

`PUT /orders/{id}` takes only `lines` and replaces them; the customer cannot change. Products already
on the order keep their original price, and newly added ones get the current price. Deleting an order
deletes its lines. Deleting a customer with orders, or a product that is on an order, gives `409`.

`OrderRepository` shows the same join twice, for comparison: `findById` uses the SQL Object API and
`findAll` the fluent API.

```sh
curl -i localhost:8080/orders -H 'Content-Type: application/json' \
  -d '{"customerId": 1, "lines": [{"productId": 1, "quantity": 2}]}'
```

## Tables

```mermaid
erDiagram
    customer ||--o{ orders : places
    orders ||--|{ order_line : contains
    product ||--o{ order_line : "appears on"

    customer {
        bigint id PK
        varchar name
        varchar email UK
    }
    orders {
        bigint id PK
        bigint customer_id FK
        timestamptz placed_at
    }
    order_line {
        bigint order_id PK, FK
        bigint product_id PK, FK
        integer quantity
        numeric unit_price
    }
    product {
        bigint id PK
        varchar name UK
        numeric price
    }
```

The database does not itself require an order to have a line; the API enforces that.

## Exercises

Practise joins by writing the queries behind four endpoints. Each is an unimplemented method in
`OrderRepository`, and its endpoint answers `500` until you replace it, for example with an
`@SqlQuery` method or the fluent API. An unknown id already gives `404`.

1. **A customer's orders with their lines** - `findByCustomerId`, behind
   `GET /customers/{id}/orders`. Return the same shape as `GET /orders/{id}`, with orders sorted by
   id and lines by product id. A customer with no orders gives `[]`.
2. **The orders containing a product, with who placed them** - `findByProductId`, behind
   `GET /products/{id}/orders`. Return each order's `id`, `placedAt` and `customer`, sorted by order
   id. A product that was never ordered gives `[]`.
3. **Total spent per customer, including customers with no orders** - `findCustomerSpending`, behind
   `GET /customers/spending`. Return each `customer` and `totalSpent`, the sum of quantity times
   unit price over all their order lines, sorted by customer id. A customer with no orders has a
   `totalSpent` of `0`. Think `LEFT JOIN` and `GROUP BY`.
4. **Products that have never been ordered** - `findUnorderedProducts`, behind
   `GET /products/unordered`. Return the products sorted by id, or `[]` if every product has been
   ordered. This is an anti-join.

Run the exercise tests, which fail until the queries are right:

```sh
./mvnw verify -Pexercises
```

A migration adds sample customers, products and orders to try the endpoints with, including a
customer with no orders and a product that was never ordered. Look up their ids with
`GET /customers` and `GET /products`.

## Test

```sh
./mvnw verify
```

This leaves out the exercise tests. The tests start their own PostgreSQL with Testcontainers, so Docker must be running.
