package org.example.car_rental_management_system.models.rentals;

import java.time.LocalDate;

/**
 * Search criteria for rentals. Null values mean "do not filter by this field".
 *
 * @param text        part of customer name or vehicle plate/brand/model
 * @param status      rental status
 * @param from        rentals starting on or after this date
 * @param to          rentals starting on or before this date
 * @param overdueOnly only active rentals whose planned end date is before {@code today}
 * @param today       reference date for the overdue check
 */
public record RentalFilter(String text, RentalStatus status, LocalDate from, LocalDate to,
                           boolean overdueOnly, LocalDate today) {

    public static RentalFilter all() {
        return new RentalFilter(null, null, null, null, false, LocalDate.now());
    }
}
