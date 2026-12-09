package org.example.car_rental_management_system.models.vehicles;

import org.example.car_rental_management_system.util.Validator;

/**
 * Motorcycle. Powerful bikes (over 500 cc) can be rented only by more experienced (older) riders.
 */
public class Motorcycle extends Vehicle {
    public static final int POWERFUL_ENGINE_CC = 500;

    private int engineCc = 125;

    public Motorcycle() {
    }

    public Motorcycle(String plateNumber, String brand, String model, int year, double dailyRate, int engineCc) {
        super(plateNumber, brand, model, year, dailyRate);
        setEngineCc(engineCc);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.MOTORCYCLE;
    }

    @Override
    public double getDepositAmount() {
        return 250.0;
    }

    @Override
    public double getInsuranceRatePerDay() {
        return 10.0;
    }

    @Override
    public int getMinimumDriverAge() {
        return engineCc > POWERFUL_ENGINE_CC ? 24 : 21;
    }

    @Override
    public int getServiceIntervalKm() {
        return 6_000;
    }

    @Override
    public String getSpecificationSummary() {
        return engineCc + " cc";
    }

    public int getEngineCc() {
        return engineCc;
    }

    public void setEngineCc(int engineCc) {
        this.engineCc = Validator.requireRange(engineCc, 50, 2500, "Engine (cc)");
    }
}
