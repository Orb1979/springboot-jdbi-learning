package com.example.jdbitest.service;

import java.math.BigDecimal;
import java.util.Arrays;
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

    /**
     * Finds products whose name contains each word of the query, in any order and ignoring case.
     * Words may be partial, so "foun pen" finds "Fountain pen". A blank query returns all products.
     */
    @Transactional(readOnly = true)
    public List<Product> searchByName(String query) {
        return products.findByNameLikeAll(containsPatterns(query));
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

    /**
     * turns the text the user typed into the list of ILIKE patterns the repository needs
     * an ILIKE pattern like %pen% asks one yes/no question about each product: does the name contain "pen" anywhere?
     */
    private static List<String> containsPatterns(String query) {
        return Arrays.stream(query.strip().split("\\s+"))
                .filter(term -> !term.isEmpty())
                .map(term -> "%" + escapeLikeWildcards(term) + "%")
                .toList();
    }

    /** In ILIKE, % means "any characters" and _ means "one character". A user who searches for "%"
     * wants a literal percent sign, but the pattern "%%%" would match every product.
     * Putting a \ in front turns a wildcard into a plain character: "%\%%" matches only names
     * containing "%", such as "100% cotton".
     * The \ itself is escaped first, so the \ added before % and _ are not escaped again.
     */
    private static String escapeLikeWildcards(String term) {
        return term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }


}
