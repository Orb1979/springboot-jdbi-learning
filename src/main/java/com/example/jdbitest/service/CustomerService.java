package com.example.jdbitest.service;

import java.util.List;
import java.util.function.Supplier;

import com.example.jdbitest.model.Customer;
import com.example.jdbitest.repository.CustomerRepository;
import com.example.jdbitest.service.exception.CustomerInUseException;
import com.example.jdbitest.service.exception.CustomerNotFoundException;
import com.example.jdbitest.service.exception.DuplicateEmailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customers;

    public CustomerService(CustomerRepository customers) {
        this.customers = customers;
    }

    @Transactional
    public Customer create(String name, String email) {
        return rejectingDuplicateEmail(email, () -> customers.insert(name, email));
    }

    @Transactional(readOnly = true)
    public Customer get(long id) {
        return customers.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Customer> list() {
        return customers.findAll();
    }

    @Transactional(readOnly = true)
    public List<Customer> listByName(String name) {
        return customers.findByName(name);
    }

    @Transactional
    public Customer update(long id, String name, String email) {
        return rejectingDuplicateEmail(email, () -> customers.update(id, name, email))
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @Transactional
    public void delete(long id) {
        int deleted = ConstraintViolations.onStillReferenced(
                () -> customers.delete(id), cause -> new CustomerInUseException(id, cause));
        if (deleted == 0) {
            throw new CustomerNotFoundException(id);
        }
    }

    private static <T> T rejectingDuplicateEmail(String email, Supplier<T> write) {
        return ConstraintViolations.onDuplicate(write, cause -> new DuplicateEmailException(email, cause));
    }
}
