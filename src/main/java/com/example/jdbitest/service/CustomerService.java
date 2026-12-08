package com.example.jdbitest.service;

import java.sql.SQLException;
import java.util.List;
import java.util.function.Supplier;

import com.example.jdbitest.model.Customer;
import com.example.jdbitest.repository.CustomerRepository;
import org.jdbi.v3.core.statement.UnableToExecuteStatementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private static final String UNIQUE_VIOLATION = "23505";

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

    @Transactional
    public Customer update(long id, String name, String email) {
        return rejectingDuplicateEmail(email, () -> customers.update(id, name, email))
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @Transactional
    public void delete(long id) {
        if (customers.delete(id) == 0) {
            throw new CustomerNotFoundException(id);
        }
    }

    // The unique index is the only reliable check: a prior SELECT would race with concurrent writes.
    private static <T> T rejectingDuplicateEmail(String email, Supplier<T> write) {
        try {
            return write.get();
        } catch (UnableToExecuteStatementException e) {
            if (e.getCause() instanceof SQLException cause && UNIQUE_VIOLATION.equals(cause.getSQLState())) {
                throw new DuplicateEmailException(email, e);
            }
            throw e;
        }
    }
}
