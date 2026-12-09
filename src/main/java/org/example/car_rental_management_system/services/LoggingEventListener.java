package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.interfaces.RentalEventListener;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.ReturnSummary;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.util.Money;

import java.util.logging.Logger;

/** Writes every rental event to the application log (audit trail). */
public class LoggingEventListener implements RentalEventListener {
    private static final Logger LOG = Logger.getLogger("audit");

    @Override
    public void onRentalCreated(Rental rental) {
        LOG.info("Rental #" + rental.getId() + " created (" + rental.getStatus() + "), vehicle "
                + rental.getVehicleId() + ", price " + Money.format(rental.getPlannedPrice()));
    }

    @Override
    public void onVehicleReturned(Rental rental, ReturnSummary summary) {
        LOG.info("Rental #" + rental.getId() + " returned, final price " + Money.format(summary.finalPrice()));
    }

    @Override
    public void onServiceDue(Vehicle vehicle) {
        LOG.warning("Service due for " + vehicle.getDisplayName() + " (" + vehicle.getKmSinceLastService()
                + " km since last service)");
    }
}
