package org.example.car_rental_management_system.exceptions;

/**
 * Thrown when an operation is valid as input but breaks a business rule
 * (e.g. renting a vehicle that is already rented, deleting a customer with rentals).
 */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
