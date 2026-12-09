package org.example.car_rental_management_system.models.rentals;

/**
 * Result of returning a vehicle: every extra charge listed separately, so it can be shown to the customer.
 */
public record ReturnSummary(int rentalId,
                            double plannedPrice,
                            long lateDays,
                            double lateFee,
                            int extraKm,
                            double extraMileageFee,
                            double chargingFee,
                            double damageCharges,
                            double finalPrice,
                            boolean serviceDue) {

    public double totalExtras() {
        return lateFee + extraMileageFee + chargingFee + damageCharges;
    }
}
