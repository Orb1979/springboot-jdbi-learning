package com.example.jdbitest.controller;

import java.net.URI;
import java.util.List;

import com.example.jdbitest.model.Order;
import com.example.jdbitest.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    ResponseEntity<OrderResponse> place(@Valid @RequestBody OrderRequest request) {
        Order order = orderService.place(request.customerId(), request.toNewOrderLines());
        return ResponseEntity.created(URI.create("/orders/" + order.id()))
                .body(OrderResponse.from(order));
    }

    @GetMapping("/{id}")
    OrderResponse get(@PathVariable long id) {
        return OrderResponse.from(orderService.get(id));
    }

    @GetMapping
    List<OrderResponse> list() {
        return orderService.list().stream().map(OrderResponse::from).toList();
    }

    @PutMapping("/{id}")
    OrderResponse replaceLines(@PathVariable long id, @Valid @RequestBody OrderLinesRequest request) {
        return OrderResponse.from(orderService.replaceLines(id, request.toNewOrderLines()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        orderService.delete(id);
    }
}
