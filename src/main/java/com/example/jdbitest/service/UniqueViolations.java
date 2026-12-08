package com.example.jdbitest.service;

import java.sql.SQLException;
import java.util.function.Function;
import java.util.function.Supplier;

import org.jdbi.v3.core.statement.UnableToExecuteStatementException;

final class UniqueViolations {

    private static final String UNIQUE_VIOLATION = "23505";

    private UniqueViolations() {
    }

    // The unique index is the only reliable check: a prior SELECT would race with concurrent writes.
    static <T> T translate(Supplier<T> write, Function<Throwable, RuntimeException> duplicate) {
        try {
            return write.get();
        } catch (UnableToExecuteStatementException e) {
            if (e.getCause() instanceof SQLException cause && UNIQUE_VIOLATION.equals(cause.getSQLState())) {
                throw duplicate.apply(e);
            }
            throw e;
        }
    }
}
