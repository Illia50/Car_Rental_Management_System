package org.example.car_rental_management_system.models.vehicles;

import org.example.car_rental_management_system.interfaces.Chargeable;
import org.example.car_rental_management_system.util.Validator;

/**
 * Electric car: third level of the hierarchy (Vehicle -> Car -> ElectricCar).
 * All electric cars are automatic, but no automatic surcharge is applied.
 */
public class ElectricCar extends Car implements Chargeable {
    private double batteryCapacityKwh = 50;
    private int rangeKm = 300;

    public ElectricCar() {
        setTransmission(Transmission.AUTOMATIC);
    }

    public ElectricCar(String plateNumber, String brand, String model, int year, double dailyRate,
                       int seats, double batteryCapacityKwh, int rangeKm) {
        super(plateNumber, brand, model, year, dailyRate, seats, Transmission.AUTOMATIC);
        setBatteryCapacityKwh(batteryCapacityKwh);
        setRangeKm(rangeKm);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.ELECTRIC_CAR;
    }

    @Override
    public double getDepositAmount() {
        return 500.0;
    }

    @Override
    public double getInsuranceRatePerDay() {
        return 15.0;
    }

    @Override
    public int getServiceIntervalKm() {
        return 30_000;
    }

    @Override
    public double calculateRentalPrice(long days) {
        requireValidDays(days);
        return getDailyRate() * days;
    }

    @Override
    public String getSpecificationSummary() {
        return getSeats() + " seats, " + batteryCapacityKwh + " kWh, " + rangeKm + " km range";
    }

    @Override
    public void setTransmission(Transmission transmission) {
        super.setTransmission(Transmission.AUTOMATIC);
    }

    @Override
    public double getBatteryCapacityKwh() {
        return batteryCapacityKwh;
    }

    public void setBatteryCapacityKwh(double batteryCapacityKwh) {
        this.batteryCapacityKwh = Validator.requireRange(batteryCapacityKwh, 10, 200, "Battery capacity (kWh)");
    }

    @Override
    public int getRangeKm() {
        return rangeKm;
    }

    public void setRangeKm(int rangeKm) {
        this.rangeKm = Validator.requireRange(rangeKm, 50, 1000, "Range (km)");
    }
}
