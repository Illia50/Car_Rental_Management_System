package org.example.car_rental_management_system.exceptions;

/**
 * Thrown when user input or object state is invalid (e.g. negative price, malformed e-mail).
 * Messages are written for the end user and are shown directly in dialogs.
 */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
