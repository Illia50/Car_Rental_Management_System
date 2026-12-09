package org.example.car_rental_management_system.models.payment.rates;

import org.example.car_rental_management_system.interfaces.PricingStrategy;

/** Rentals of 7-29 days: 10 % discount. */
public class WeeklyRate implements PricingStrategy {
    public static final int MIN_DAYS = 7;
    private static final double DISCOUNT = 0.10;

    @Override
    public double calculateTotal(double basePrice, long days) {
        return basePrice * (1 - DISCOUNT);
    }

    @Override
    public String getName() {
        return "Weekly rate (-10 %)";
    }
}
