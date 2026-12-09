package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.interfaces.PricingStrategy;
import org.example.car_rental_management_system.models.payment.PriceQuote;
import org.example.car_rental_management_system.models.payment.rates.LongTermRate;
import org.example.car_rental_management_system.models.payment.rates.StandardRate;
import org.example.car_rental_management_system.models.payment.rates.WeeklyRate;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.util.Money;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Calculates rental prices. The vehicle object supplies its own base price, deposit and insurance
 * (polymorphism); the duration-based discount comes from the selected {@link PricingStrategy}.
 */
public class PricingService {
    public static final double LATE_FEE_MULTIPLIER = 1.5;
    public static final int INCLUDED_KM_PER_DAY = 300;
    public static final double EXTRA_KM_PRICE = 0.20;

    public PricingStrategy strategyFor(long days) {
        if (days >= LongTermRate.MIN_DAYS) {
            return new LongTermRate();
        }
        if (days >= WeeklyRate.MIN_DAYS) {
            return new WeeklyRate();
        }
        return new StandardRate();
    }

    public PriceQuote quote(Vehicle vehicle, LocalDate start, LocalDate end, boolean withInsurance) {
        long days = ChronoUnit.DAYS.between(start, end);
        double base = vehicle.calculateRentalPrice(days);
        PricingStrategy strategy = strategyFor(days);
        double discounted = strategy.calculateTotal(base, days);
        double insurance = withInsurance ? vehicle.getInsuranceRatePerDay() * days : 0.0;
        return new PriceQuote(days, Money.round(base), Money.round(base - discounted), Money.round(insurance),
                Money.round(discounted + insurance), vehicle.getDepositAmount(), strategy.getName());
    }

    /** Each day after the planned end is charged at 150 % of the agreed daily rate. */
    public double lateFee(Rental rental, LocalDate returnDate) {
        return Money.round(rental.getLateDays(returnDate) * rental.getDailyRate() * LATE_FEE_MULTIPLIER);
    }

    /** Kilometres above the free allowance (300 km per rental day). */
    public int extraKilometres(Rental rental, int endMileage, LocalDate returnDate) {
        long days = Math.max(1, ChronoUnit.DAYS.between(rental.getStartDate(), returnDate));
        long allowed = days * INCLUDED_KM_PER_DAY;
        long driven = endMileage - rental.getStartMileage();
        return (int) Math.max(0, driven - allowed);
    }

    public double extraMileageFee(int extraKm) {
        return Money.round(extraKm * EXTRA_KM_PRICE);
    }
}
