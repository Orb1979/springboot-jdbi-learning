package com.example.jdbitest.controller;

import com.example.jdbitest.service.exception.CustomerNotFoundException;
import com.example.jdbitest.service.exception.DuplicateEmailException;
import com.example.jdbitest.service.exception.DuplicateProductNameException;
import com.example.jdbitest.service.exception.ProductNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({CustomerNotFoundException.class, ProductNotFoundException.class})
    ProblemDetail handleNotFound(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({DuplicateEmailException.class, DuplicateProductNameException.class})
    ProblemDetail handleDuplicate(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
