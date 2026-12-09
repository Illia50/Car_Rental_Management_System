package org.example.car_rental_management_system.interfaces;

/**
 * Capability of an object that needs periodic technical service.
 * Every vehicle is maintainable, but each type defines its own service interval.
 */
public interface Maintainable {
    /** Number of kilometres between two scheduled services. */
    int getServiceIntervalKm();

    /** Kilometres driven since the last completed service. */
    int getKmSinceLastService();

    default boolean isServiceDue() {
        return getKmSinceLastService() >= getServiceIntervalKm();
    }

    default int getKmUntilService() {
        return getServiceIntervalKm() - getKmSinceLastService();
    }
}
