package org.example.car_rental_management_system.models.payment.rates;

import org.example.car_rental_management_system.interfaces.PricingStrategy;

/** Short rentals (1-6 days): no discount. */
public class StandardRate implements PricingStrategy {
    @Override
    public double calculateTotal(double basePrice, long days) {
        return basePrice;
    }

    @Override
    public String getName() {
        return "Standard rate";
    }
}
