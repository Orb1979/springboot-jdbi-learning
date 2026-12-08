package com.example.jdbitest.controller;

import com.example.jdbitest.service.exception.CustomerInUseException;
import com.example.jdbitest.service.exception.CustomerNotFoundException;
import com.example.jdbitest.service.exception.DuplicateEmailException;
import com.example.jdbitest.service.exception.DuplicateProductNameException;
import com.example.jdbitest.service.exception.OrderNotFoundException;
import com.example.jdbitest.service.exception.ProductInUseException;
import com.example.jdbitest.service.exception.ProductNotFoundException;
import com.example.jdbitest.service.exception.UnknownCustomerException;
import com.example.jdbitest.service.exception.UnknownProductException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({
        CustomerNotFoundException.class,
        ProductNotFoundException.class,
        OrderNotFoundException.class
    })
    ProblemDetail handleNotFound(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({
        DuplicateEmailException.class,
        DuplicateProductNameException.class,
        CustomerInUseException.class,
        ProductInUseException.class
    })
    ProblemDetail handleConflict(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler({UnknownCustomerException.class, UnknownProductException.class})
    ProblemDetail handleUnknownReference(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
    }
}
