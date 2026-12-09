package org.example.car_rental_management_system.models.vehicles;

import org.example.car_rental_management_system.util.Validator;

/**
 * Passenger car. Automatic gearbox costs a little more per day.
 */
public class Car extends Vehicle {
    public static final double AUTOMATIC_SURCHARGE_PER_DAY = 3.0;

    private int seats = 5;
    private Transmission transmission = Transmission.MANUAL;

    public Car() {
    }

    public Car(String plateNumber, String brand, String model, int year, double dailyRate,
               int seats, Transmission transmission) {
        super(plateNumber, brand, model, year, dailyRate);
        setSeats(seats);
        setTransmission(transmission);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.CAR;
    }

    @Override
    public double getDepositAmount() {
        return 300.0;
    }

    @Override
    public double getInsuranceRatePerDay() {
        return 12.0;
    }

    @Override
    public int getMinimumDriverAge() {
        return 21;
    }

    @Override
    public int getServiceIntervalKm() {
        return 15_000;
    }

    @Override
    public double calculateRentalPrice(long days) {
        double price = super.calculateRentalPrice(days);
        if (transmission == Transmission.AUTOMATIC) {
            price += AUTOMATIC_SURCHARGE_PER_DAY * days;
        }
        return price;
    }

    @Override
    public String getSpecificationSummary() {
        return seats + " seats, " + transmission;
    }

    public int getSeats() {
        return seats;
    }

    public void setSeats(int seats) {
        this.seats = Validator.requireRange(seats, 2, 9, "Seats");
    }

    public Transmission getTransmission() {
        return transmission;
    }

    public void setTransmission(Transmission transmission) {
        this.transmission = Validator.requireNonNull(transmission, "Transmission");
    }
}
