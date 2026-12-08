package com.example.jdbitest.service.exception;

public class UnknownCustomerException extends RuntimeException {

    public UnknownCustomerException(long id) {
        super("Customer " + id + " does not exist");
    }
}
