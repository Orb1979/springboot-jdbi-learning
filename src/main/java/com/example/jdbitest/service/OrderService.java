package com.example.jdbitest.service;

import java.util.List;

import com.example.jdbitest.model.CustomerSpending;
import com.example.jdbitest.model.NewOrderLine;
import com.example.jdbitest.model.Order;
import com.example.jdbitest.model.OrderSummary;
import com.example.jdbitest.model.Product;
import com.example.jdbitest.repository.CustomerRepository;
import com.example.jdbitest.repository.OrderRepository;
import com.example.jdbitest.repository.ProductRepository;
import com.example.jdbitest.service.exception.CustomerNotFoundException;
import com.example.jdbitest.service.exception.OrderNotFoundException;
import com.example.jdbitest.service.exception.ProductNotFoundException;
import com.example.jdbitest.service.exception.UnknownCustomerException;
import com.example.jdbitest.service.exception.UnknownProductException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final CustomerRepository customers;
    private final ProductRepository products;

    public OrderService(OrderRepository orders, CustomerRepository customers, ProductRepository products) {
        this.orders = orders;
        this.customers = customers;
        this.products = products;
    }

    @Transactional
    public Order place(long customerId, List<NewOrderLine> lines) {
        long orderId = orders.insert(customerId)
                .orElseThrow(() -> new UnknownCustomerException(customerId));
        saveLines(orderId, lines);
        return find(orderId);
    }

    @Transactional(readOnly = true)
    public Order get(long id) {
        return find(id);
    }

    @Transactional(readOnly = true)
    public List<Order> list() {
        return orders.findAll();
    }

    @Transactional(readOnly = true)
    public List<Order> listByCustomer(long customerId) {
        customers.findById(customerId).orElseThrow(() -> new CustomerNotFoundException(customerId));
        return orders.findByCustomerId(customerId);
    }

    @Transactional(readOnly = true)
    public List<OrderSummary> listByProduct(long productId) {
        products.findById(productId).orElseThrow(() -> new ProductNotFoundException(productId));
        return orders.findByProductId(productId);
    }

    @Transactional(readOnly = true)
    public List<CustomerSpending> customerSpending() {
        return orders.findCustomerSpending();
    }

    @Transactional(readOnly = true)
    public List<Product> unorderedProducts() {
        return orders.findUnorderedProducts();
    }

    @Transactional
    public Order replaceLines(long id, List<NewOrderLine> lines) {
        lock(id);
        orders.deleteLinesExcept(id, lines.stream().map(NewOrderLine::productId).toList());
        saveLines(id, lines);
        return find(id);
    }

    @Transactional
    public void delete(long id) {
        lock(id);
        orders.deleteLines(id);
        orders.delete(id);
    }

    private void lock(long id) {
        orders.lock(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    private void saveLines(long orderId, List<NewOrderLine> lines) {
        int[] saved = orders.saveLines(orderId, lines);
        for (int i = 0; i < saved.length; i++) {
            if (saved[i] == 0) {
                throw new UnknownProductException(lines.get(i).productId());
            }
        }
    }

    private Order find(long id) {
        return orders.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }
}
