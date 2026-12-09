package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.interfaces.RentalEventListener;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.ReturnSummary;
import org.example.car_rental_management_system.models.vehicles.Vehicle;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Subject of the Observer pattern: services publish rental events, listeners (UI alerts, logging) react.
 * A failing listener is logged and does not stop the others.
 */
public class EventPublisher {
    private static final Logger LOG = Logger.getLogger(EventPublisher.class.getName());
    private final List<RentalEventListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(RentalEventListener listener) {
        listeners.add(listener);
    }

    public void unsubscribe(RentalEventListener listener) {
        listeners.remove(listener);
    }

    public void rentalCreated(Rental rental) {
        notifyAll(l -> l.onRentalCreated(rental));
    }

    public void vehicleReturned(Rental rental, ReturnSummary summary) {
        notifyAll(l -> l.onVehicleReturned(rental, summary));
    }

    public void serviceDue(Vehicle vehicle) {
        notifyAll(l -> l.onServiceDue(vehicle));
    }

    private void notifyAll(Consumer<RentalEventListener> action) {
        for (RentalEventListener listener : listeners) {
            try {
                action.accept(listener);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Event listener failed", e);
            }
        }
    }
}
