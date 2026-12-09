package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.models.payment.PriceQuote;
import org.example.car_rental_management_system.models.payment.rates.LongTermRate;
import org.example.car_rental_management_system.models.payment.rates.StandardRate;
import org.example.car_rental_management_system.models.payment.rates.WeeklyRate;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.vehicles.Car;
import org.example.car_rental_management_system.models.vehicles.Transmission;
import org.example.car_rental_management_system.models.vehicles.Van;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class PricingServiceTest {
    private final PricingService pricing = new PricingService();

    @ParameterizedTest(name = "{0} days -> {1}")
    @CsvSource({"1, Standard", "6, Standard", "7, Weekly", "29, Weekly", "30, LongTerm", "90, LongTerm"})
    void strategyBoundaries(long days, String expected) {
        Class<?> type = switch (expected) {
            case "Standard" -> StandardRate.class;
            case "Weekly" -> WeeklyRate.class;
            default -> LongTermRate.class;
        };
        assertInstanceOf(type, pricing.strategyFor(days));
    }

    @Test
    void quoteCombinesVehiclePriceDiscountAndInsurance() {
        Van van = new Van("V1", "Ford", "Transit", 2022, 60, 12, 1300); // large van: +15/day
        LocalDate start = LocalDate.of(2025, 6, 1);
        PriceQuote q = pricing.quote(van, start, start.plusDays(7), true);
        assertEquals(7, q.days());
        assertEquals(525.0, q.basePrice(), 0.001);    // (60 + 15) * 7
        assertEquals(52.5, q.discount(), 0.001);      // weekly -10 %
        assertEquals(126.0, q.insurance(), 0.001);    // 18 * 7
        assertEquals(598.5, q.total(), 0.001);
        assertEquals(400.0, q.deposit(), 0.001);
    }

    @Test
    void lateFeeAndExtraMileage() {
        Rental r = new Rental();
        r.setPeriod(LocalDate.of(2025, 6, 1), LocalDate.of(2025, 6, 4)); // 3 days
        r.setDailyRate(40);
        r.setStartMileage(10_000);
        assertEquals(0.0, pricing.lateFee(r, LocalDate.of(2025, 6, 4)));
        assertEquals(120.0, pricing.lateFee(r, LocalDate.of(2025, 6, 6)), 0.001); // 2 days * 40 * 1.5

        LocalDate returned = LocalDate.of(2025, 6, 4);
        assertEquals(0, pricing.extraKilometres(r, 10_900, returned));     // exactly 3 * 300
        assertEquals(1, pricing.extraKilometres(r, 10_901, returned));
        assertEquals(20.0, pricing.extraMileageFee(100), 0.001);
    }

    @Test
    void automaticCarSurchargeInQuote() {
        Car auto = new Car("C1", "VW", "Golf", 2022, 38, 5, Transmission.AUTOMATIC);
        LocalDate start = LocalDate.of(2025, 6, 1);
        assertEquals(123.0, pricing.quote(auto, start, start.plusDays(3), false).total(), 0.001);
    }
}
