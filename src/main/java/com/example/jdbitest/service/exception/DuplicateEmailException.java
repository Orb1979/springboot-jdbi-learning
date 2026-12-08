package com.example.jdbitest.service.exception;

public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String email, Throwable cause) {
        super("A customer with email " + email + " already exists", cause);
    }
}
