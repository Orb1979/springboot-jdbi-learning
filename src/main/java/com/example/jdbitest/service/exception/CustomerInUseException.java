package com.example.jdbitest.service.exception;

public class CustomerInUseException extends RuntimeException {

    public CustomerInUseException(long id, Throwable cause) {
        super("Customer " + id + " has orders", cause);
    }
}
