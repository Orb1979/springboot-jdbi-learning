package com.example.jdbitest.service.exception;

public class UnknownProductException extends RuntimeException {

    public UnknownProductException(long id) {
        super("Product " + id + " does not exist");
    }
}
