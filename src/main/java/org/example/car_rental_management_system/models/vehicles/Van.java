package org.example.car_rental_management_system.models.vehicles;

import org.example.car_rental_management_system.util.Validator;

/**
 * Cargo van. Large vans (more than 10 m3) have a daily surcharge and require an older driver.
 */
public class Van extends Vehicle {
    public static final double LARGE_VAN_VOLUME_M3 = 10.0;
    public static final double LARGE_VAN_SURCHARGE_PER_DAY = 15.0;

    private double cargoVolumeM3 = 8;
    private int maxLoadKg = 1000;

    public Van() {
    }

    public Van(String plateNumber, String brand, String model, int year, double dailyRate,
               double cargoVolumeM3, int maxLoadKg) {
        super(plateNumber, brand, model, year, dailyRate);
        setCargoVolumeM3(cargoVolumeM3);
        setMaxLoadKg(maxLoadKg);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.VAN;
    }

    @Override
    public double getDepositAmount() {
        return 400.0;
    }

    @Override
    public double getInsuranceRatePerDay() {
        return 18.0;
    }

    @Override
    public int getMinimumDriverAge() {
        return 23;
    }

    @Override
    public int getServiceIntervalKm() {
        return 20_000;
    }

    public boolean isLarge() {
        return cargoVolumeM3 > LARGE_VAN_VOLUME_M3;
    }

    @Override
    public double calculateRentalPrice(long days) {
        double price = super.calculateRentalPrice(days);
        if (isLarge()) {
            price += LARGE_VAN_SURCHARGE_PER_DAY * days;
        }
        return price;
    }

    @Override
    public String getSpecificationSummary() {
        return cargoVolumeM3 + " m3, max " + maxLoadKg + " kg";
    }

    public double getCargoVolumeM3() {
        return cargoVolumeM3;
    }

    public void setCargoVolumeM3(double cargoVolumeM3) {
        this.cargoVolumeM3 = Validator.requireRange(cargoVolumeM3, 1, 50, "Cargo volume (m3)");
    }

    public int getMaxLoadKg() {
        return maxLoadKg;
    }

    public void setMaxLoadKg(int maxLoadKg) {
        this.maxLoadKg = Validator.requireRange(maxLoadKg, 100, 5000, "Max load (kg)");
    }
}
