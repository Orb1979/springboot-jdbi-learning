package com.example.jdbitest.repository;

import java.util.List;
import java.util.Optional;

import com.example.jdbitest.model.Customer;
import org.jdbi.v3.sqlobject.config.RegisterConstructorMapper;
import org.jdbi.v3.sqlobject.statement.GetGeneratedKeys;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;

@RegisterConstructorMapper(Customer.class)
public interface CustomerRepository {

    @SqlUpdate("INSERT INTO customer (name, email) VALUES (:name, :email)")
    @GetGeneratedKeys
    Customer insert(String name, String email);

    @SqlQuery("SELECT id, name, email FROM customer WHERE id = :id")
    Optional<Customer> findById(long id);

    @SqlQuery("SELECT id, name, email FROM customer ORDER BY id")
    List<Customer> findAll();

    @SqlQuery("""
            SELECT id, name, email FROM customer
            WHERE EXISTS (
                SELECT 1
                FROM regexp_split_to_table(lower(trim(:name)), '\\s+') AS term
                WHERE term <> '' AND term = ANY (regexp_split_to_array(lower(customer.name), '\\s+')))
            ORDER BY id""")
    List<Customer> findByName(String name);

    @SqlQuery("UPDATE customer SET name = :name, email = :email WHERE id = :id RETURNING id, name, email")
    Optional<Customer> update(long id, String name, String email);

    @SqlUpdate("DELETE FROM customer WHERE id = :id")
    int delete(long id);
}
