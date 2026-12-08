package com.example.jdbitest.service;

import java.util.List;

import com.example.jdbitest.model.NewOrderLine;
import com.example.jdbitest.model.Order;
import com.example.jdbitest.repository.OrderRepository;
import com.example.jdbitest.service.exception.OrderNotFoundException;
import com.example.jdbitest.service.exception.UnknownCustomerException;
import com.example.jdbitest.service.exception.UnknownProductException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orders;

    public OrderService(OrderRepository orders) {
        this.orders = orders;
    }

    @Transactional
    public Order place(long customerId, List<NewOrderLine> lines) {
        long orderId = orders.insert(customerId)
                .orElseThrow(() -> new UnknownCustomerException(customerId));
        addLines(orderId, lines);
        return find(orderId);
    }

    @Transactional(readOnly = true)
    public Order get(long id) {
        return find(id);
    }

    private void addLines(long orderId, List<NewOrderLine> lines) {
        int[] inserted = orders.insertLines(orderId, lines);
        for (int i = 0; i < inserted.length; i++) {
            if (inserted[i] == 0) {
                throw new UnknownProductException(lines.get(i).productId());
            }
        }
    }

    private Order find(long id) {
        return orders.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }
}
