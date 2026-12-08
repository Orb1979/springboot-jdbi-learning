package com.example.jdbitest.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Supplier;

import com.example.jdbitest.model.Product;
import com.example.jdbitest.repository.ProductRepository;
import com.example.jdbitest.service.exception.DuplicateProductNameException;
import com.example.jdbitest.service.exception.ProductInUseException;
import com.example.jdbitest.service.exception.ProductNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    @Transactional
    public Product create(String name, BigDecimal price) {
        return rejectingDuplicateName(name, () -> products.insert(name, price));
    }

    @Transactional(readOnly = true)
    public Product get(long id) {
        return products.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Product> list() {
        return products.findAll();
    }

    @Transactional
    public Product update(long id, String name, BigDecimal price) {
        return rejectingDuplicateName(name, () -> products.update(id, name, price))
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Transactional
    public void delete(long id) {
        int deleted = ConstraintViolations.onStillReferenced(
                () -> products.delete(id), cause -> new ProductInUseException(id, cause));
        if (deleted == 0) {
            throw new ProductNotFoundException(id);
        }
    }

    private static <T> T rejectingDuplicateName(String name, Supplier<T> write) {
        return ConstraintViolations.onDuplicate(write, cause -> new DuplicateProductNameException(name, cause));
    }
}
