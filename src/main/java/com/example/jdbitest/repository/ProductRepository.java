package com.example.jdbitest.repository;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import com.example.jdbitest.model.Product;
import org.jdbi.v3.sqlobject.config.RegisterConstructorMapper;
import org.jdbi.v3.sqlobject.customizer.BindMap;
import org.jdbi.v3.sqlobject.customizer.Define;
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

    /** Products whose name matches every ILIKE pattern; no patterns matches all products. */
    default List<Product> findByNameLikeAll(List<String> patterns) {
        Map<String, String> binds = new LinkedHashMap<>();
        patterns.forEach(pattern -> binds.put("pattern" + binds.size(), pattern));
        String condition = binds.isEmpty() ? "TRUE" : binds.keySet().stream()
                .map(name -> "name ILIKE :" + name)
                .collect(Collectors.joining(" AND "));
        return findByNameCondition(condition, binds);
    }

    // One ILIKE per pattern, because the trigram index is not used for ILIKE ALL(array).
    // The condition is spliced into the SQL, so only findByNameLikeAll may build it, from bind names alone.
    @SqlQuery("SELECT id, name, price FROM product WHERE <condition> ORDER BY id")
    List<Product> findByNameCondition(@Define("condition") String condition, @BindMap Map<String, String> patterns);

    @SqlQuery("UPDATE product SET name = :name, price = :price WHERE id = :id RETURNING id, name, price")
    Optional<Product> update(long id, String name, BigDecimal price);

    @SqlUpdate("DELETE FROM product WHERE id = :id")
    int delete(long id);
}
