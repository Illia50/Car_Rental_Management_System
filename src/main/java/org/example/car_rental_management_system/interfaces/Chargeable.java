package org.example.car_rental_management_system.interfaces;

import org.example.car_rental_management_system.exceptions.ValidationException;

/**
 * Capability of a vehicle that runs on a battery. A customer has to return it charged
 * to at least {@link #REQUIRED_RETURN_LEVEL} percent, otherwise a charging fee is applied.
 */
public interface Chargeable {
    int REQUIRED_RETURN_LEVEL = 80;
    double ENERGY_PRICE_PER_KWH = 0.35;

    double getBatteryCapacityKwh();

    int getRangeKm();

    /**
     * Cost of recharging the battery from the returned level back to 100 %.
     *
     * @param returnedBatteryPercent battery level on return (0..100)
     * @return fee in euros, 0 when the level meets the requirement
     */
    default double calculateChargingCost(int returnedBatteryPercent) {
        if (returnedBatteryPercent < 0 || returnedBatteryPercent > 100) {
            throw new ValidationException("Battery level must be between 0 and 100 %.");
        }
        if (returnedBatteryPercent >= REQUIRED_RETURN_LEVEL) {
            return 0.0;
        }
        double missingKwh = getBatteryCapacityKwh() * (100 - returnedBatteryPercent) / 100.0;
        return Math.round(missingKwh * ENERGY_PRICE_PER_KWH * 100.0) / 100.0;
    }
}
