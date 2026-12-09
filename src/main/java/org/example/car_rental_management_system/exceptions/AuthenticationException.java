package org.example.car_rental_management_system.exceptions;

/**
 * Thrown when login fails (unknown user, wrong password or deactivated account).
 */
public class AuthenticationException extends RuntimeException {
    public AuthenticationException(String message) {
        super(message);
    }
}
