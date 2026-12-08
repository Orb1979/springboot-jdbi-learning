CREATE TABLE customer (
    id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name  VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL
);

CREATE UNIQUE INDEX customer_email_key ON customer (lower(email));
