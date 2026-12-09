package org.example.car_rental_management_system.exceptions;

/**
 * Technical exception: wraps {@link java.sql.SQLException} so that upper layers
 * do not depend on JDBC classes.
 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
