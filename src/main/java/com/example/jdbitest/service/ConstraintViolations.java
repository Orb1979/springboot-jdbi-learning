package com.example.jdbitest.service;

import java.sql.SQLException;
import java.util.function.Function;
import java.util.function.Supplier;

import org.jdbi.v3.core.statement.UnableToExecuteStatementException;

// The database constraint is the only reliable check: a prior SELECT would race with concurrent writes.
final class ConstraintViolations {

    private static final String UNIQUE_VIOLATION = "23505";
    private static final String FOREIGN_KEY_VIOLATION = "23503";

    private ConstraintViolations() {
    }

    static <T> T onDuplicate(Supplier<T> write, Function<Throwable, RuntimeException> duplicate) {
        return translate(UNIQUE_VIOLATION, write, duplicate);
    }

    static <T> T onStillReferenced(Supplier<T> delete, Function<Throwable, RuntimeException> inUse) {
        return translate(FOREIGN_KEY_VIOLATION, delete, inUse);
    }

    private static <T> T translate(String sqlState, Supplier<T> statement,
            Function<Throwable, RuntimeException> translation) {
        try {
            return statement.get();
        } catch (UnableToExecuteStatementException e) {
            if (e.getCause() instanceof SQLException cause && sqlState.equals(cause.getSQLState())) {
                throw translation.apply(e);
            }
            throw e;
        }
    }
}
