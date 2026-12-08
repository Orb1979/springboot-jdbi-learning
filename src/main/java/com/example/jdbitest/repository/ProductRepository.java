package com.example.jdbitest.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.example.jdbitest.model.Product;
import org.jdbi.v3.sqlobject.config.RegisterConstructorMapper;
import org.jdbi.v3.sqlobject.statement.GetGeneratedKeys;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;

@RegisterConstructorMapper(Product.class)
public interface ProductRepository {

    @SqlUpdate("INSERT INTO product (name, price) VALUES (:name, :price)")
    @GetGeneratedKeys
    Product insert(String name, BigDecimal price);

    @SqlQuery("SELECT id, name, price FROM product WHERE id = :id")
    Optional<Product> findById(long id);

    @SqlQuery("SELECT id, name, price FROM product ORDER BY id")
    List<Product> findAll();

    @SqlQuery("UPDATE product SET name = :name, price = :price WHERE id = :id RETURNING id, name, price")
    Optional<Product> update(long id, String name, BigDecimal price);

    @SqlUpdate("DELETE FROM product WHERE id = :id")
    int delete(long id);
}
