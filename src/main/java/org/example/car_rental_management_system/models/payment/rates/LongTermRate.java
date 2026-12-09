package org.example.car_rental_management_system.models.payment.rates;

import org.example.car_rental_management_system.interfaces.PricingStrategy;

/** Rentals of 30 days or more: 20 % discount. */
public class LongTermRate implements PricingStrategy {
    public static final int MIN_DAYS = 30;
    private static final double DISCOUNT = 0.20;

    @Override
    public double calculateTotal(double basePrice, long days) {
        return basePrice * (1 - DISCOUNT);
    }

    @Override
    public String getName() {
        return "Long-term rate (-20 %)";
    }
}
