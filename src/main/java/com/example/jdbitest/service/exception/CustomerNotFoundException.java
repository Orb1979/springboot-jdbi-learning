package com.example.jdbitest.service.exception;

public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(long id) {
        super("Customer " + id + " not found");
    }
}
