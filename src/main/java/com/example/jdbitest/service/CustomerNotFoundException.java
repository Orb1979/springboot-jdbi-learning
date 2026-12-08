package com.example.jdbitest.service;

public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(long id) {
        super("Customer " + id + " not found");
    }
}
