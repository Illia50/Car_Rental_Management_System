package org.example.car_rental_management_system.models.vehicles;

import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.interfaces.Maintainable;
import org.example.car_rental_management_system.util.Validator;

import java.time.Year;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Base class of the vehicle hierarchy (Vehicle -> Car -> ElectricCar, Vehicle -> Van, Vehicle -> Motorcycle).
 * Holds the data shared by all vehicles and protects it with validating setters (encapsulation).
 * Each subclass defines its own deposit, insurance, driver age and service rules (polymorphism).
 */
public abstract class Vehicle implements Maintainable {
    public static final int MIN_PRODUCTION_YEAR = 1990;
    private static final Pattern PLATE = Pattern.compile("^[A-Z0-9-]{2,10}$");

    private int id;
    private String plateNumber;
    private String brand;
    private String model;
    private int productionYear = Year.now().getValue();
    private double dailyRate = 1;
    private int mileage;
    private int lastServiceMileage;
    private VehicleStatus status = VehicleStatus.AVAILABLE;

    protected Vehicle() {
    }

    protected Vehicle(String plateNumber, String brand, String model, int productionYear, double dailyRate) {
        setPlateNumber(plateNumber);
        setBrand(brand);
        setModel(model);
        setProductionYear(productionYear);
        setDailyRate(dailyRate);
    }

    // ---------- behaviour defined by every concrete vehicle type ----------

    public abstract VehicleType getType();

    /** Refundable security deposit taken at the start of a rental. */
    public abstract double getDepositAmount();

    /** Price of the optional full insurance per rental day. */
    public abstract double getInsuranceRatePerDay();

    /** Youngest age at which a customer may rent this vehicle. */
    public abstract int getMinimumDriverAge();

    /** Short human-readable description of type-specific attributes. */
    public abstract String getSpecificationSummary();

    /**
     * Base price of a rental before duration discounts. Subclasses add their own surcharges.
     */
    public double calculateRentalPrice(long days) {
        requireValidDays(days);
        return dailyRate * days;
    }

    protected static void requireValidDays(long days) {
        if (days <= 0) {
            throw new ValidationException("Rental period must be at least 1 day.");
        }
    }

    // ---------- Maintainable ----------

    @Override
    public int getKmSinceLastService() {
        return mileage - lastServiceMileage;
    }

    public boolean isAvailable() {
        return status == VehicleStatus.AVAILABLE;
    }

    /** Called when a vehicle comes back from a rental. Mileage can never decrease. */
    public void registerMileage(int newMileage) {
        if (newMileage < mileage) {
            throw new ValidationException("New mileage (" + newMileage + " km) cannot be lower than the current mileage ("
                    + mileage + " km).");
        }
        this.mileage = newMileage;
    }

    /** Called when a service has been completed. */
    public void markServiced() {
        this.lastServiceMileage = mileage;
    }

    // ---------- getters / setters ----------

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getPlateNumber() {
        return plateNumber;
    }

    public void setPlateNumber(String plateNumber) {
        String normalised = plateNumber == null ? null : plateNumber.trim().toUpperCase(Locale.ROOT).replace(" ", "");
        this.plateNumber = Validator.requirePattern(normalised, PLATE, "Plate number",
                "Use 2-10 letters, digits or '-', e.g. ABC123.");
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = Validator.requireText(brand, "Brand", 40);
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = Validator.requireText(model, "Model", 40);
    }

    public int getProductionYear() {
        return productionYear;
    }

    public void setProductionYear(int productionYear) {
        this.productionYear = Validator.requireRange(productionYear, MIN_PRODUCTION_YEAR, Year.now().getValue() + 1,
                "Production year");
    }

    public double getDailyRate() {
        return dailyRate;
    }

    public void setDailyRate(double dailyRate) {
        this.dailyRate = Validator.requireRange(dailyRate, 1, 1000, "Daily rate");
    }

    public int getMileage() {
        return mileage;
    }

    public void setMileage(int mileage) {
        this.mileage = Validator.requireRange(mileage, 0, 2_000_000, "Mileage");
    }

    public int getLastServiceMileage() {
        return lastServiceMileage;
    }

    public void setLastServiceMileage(int lastServiceMileage) {
        this.lastServiceMileage = Validator.requireRange(lastServiceMileage, 0, 2_000_000, "Last service mileage");
    }

    public VehicleStatus getStatus() {
        return status;
    }

    public void setStatus(VehicleStatus status) {
        this.status = Validator.requireNonNull(status, "Status");
    }

    public String getDisplayName() {
        return brand + " " + model + " (" + plateNumber + ")";
    }

    @Override
    public String toString() {
        return getDisplayName();
    }
}
