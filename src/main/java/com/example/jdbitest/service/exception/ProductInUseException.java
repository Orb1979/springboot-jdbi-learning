package com.example.jdbitest.service.exception;

public class ProductInUseException extends RuntimeException {

    public ProductInUseException(long id, Throwable cause) {
        super("Product " + id + " is on an order", cause);
    }
}
