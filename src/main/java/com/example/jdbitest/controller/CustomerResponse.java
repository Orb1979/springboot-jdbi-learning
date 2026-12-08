package com.example.jdbitest.controller;

import com.example.jdbitest.model.Customer;

public record CustomerResponse(long id, String name, String email) {

    static CustomerResponse from(Customer customer) {
        return new CustomerResponse(customer.id(), customer.name(), customer.email());
    }
}
