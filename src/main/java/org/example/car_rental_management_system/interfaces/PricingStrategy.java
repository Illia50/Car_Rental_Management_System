package org.example.car_rental_management_system.interfaces;

/**
 * Strategy that turns a vehicle's base price into the price for a rental of a given length
 * (Strategy design pattern: the concrete rate is chosen at run time by PricingService).
 */
public interface PricingStrategy {
    double calculateTotal(double basePrice, long days);

    String getName();
}
