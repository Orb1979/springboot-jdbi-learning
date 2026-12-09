package com.example.jdbitest.controller;

import java.net.URI;
import java.util.List;

import com.example.jdbitest.model.Customer;
import com.example.jdbitest.service.CustomerService;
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
@RequestMapping("/customers")
public class CustomerController {

    private final CustomerService customerService;

    private final OrderService orderService;

    public CustomerController(CustomerService customerService, OrderService orderService) {
        this.customerService = customerService;
        this.orderService = orderService;
    }

    @PostMapping
    ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerRequest request) {
        Customer customer = customerService.create(request.name(), request.email());
        return ResponseEntity.created(URI.create("/customers/" + customer.id()))
                .body(CustomerResponse.from(customer));
    }

    @GetMapping("/{id}")
    CustomerResponse get(@PathVariable long id) {
        return CustomerResponse.from(customerService.get(id));
    }

    @GetMapping
    List<CustomerResponse> list() {
        return customerService.list().stream().map(CustomerResponse::from).toList();
    }

    @GetMapping("/spending")
    List<CustomerSpendingResponse> spending() {
        return orderService.customerSpending().stream().map(CustomerSpendingResponse::from).toList();
    }

    @GetMapping("/{id}/orders")
    List<OrderResponse> listOrders(@PathVariable long id) {
        return orderService.listByCustomer(id).stream().map(OrderResponse::from).toList();
    }

    @PutMapping("/{id}")
    CustomerResponse update(@PathVariable long id, @Valid @RequestBody CustomerRequest request) {
        return CustomerResponse.from(customerService.update(id, request.name(), request.email()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        customerService.delete(id);
    }
}
