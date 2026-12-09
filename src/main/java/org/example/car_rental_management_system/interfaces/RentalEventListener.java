package org.example.car_rental_management_system.interfaces;

import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.ReturnSummary;
import org.example.car_rental_management_system.models.vehicles.Vehicle;

/**
 * Observer of rental events. All methods have empty default bodies,
 * so a listener overrides only what it is interested in.
 */
public interface RentalEventListener {
    default void onRentalCreated(Rental rental) {
    }

    default void onVehicleReturned(Rental rental, ReturnSummary summary) {
    }

    default void onServiceDue(Vehicle vehicle) {
    }
}
