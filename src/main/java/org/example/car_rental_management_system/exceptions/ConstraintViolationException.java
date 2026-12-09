package org.example.car_rental_management_system.exceptions;

/**
 * A database constraint (UNIQUE, FOREIGN KEY, CHECK, NOT NULL) rejected the operation.
 */
public class ConstraintViolationException extends DataAccessException {
    public ConstraintViolationException(String message, Throwable cause) {
        super(message, cause);
    }
}
