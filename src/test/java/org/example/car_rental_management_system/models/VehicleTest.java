package org.example.car_rental_management_system.models;

import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.interfaces.Chargeable;
import org.example.car_rental_management_system.models.vehicles.Car;
import org.example.car_rental_management_system.models.vehicles.ElectricCar;
import org.example.car_rental_management_system.models.vehicles.Motorcycle;
import org.example.car_rental_management_system.models.vehicles.Transmission;
import org.example.car_rental_management_system.models.vehicles.Van;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VehicleTest {

    @Test
    @DisplayName("Each vehicle type calculates its own price (polymorphism)")
    void pricingDiffersByType() {
        List<Vehicle> fleet = List.of(
                new Car("A1", "Toyota", "Yaris", 2022, 30, 5, Transmission.MANUAL),
                new Car("A2", "Toyota", "Yaris", 2022, 30, 5, Transmission.AUTOMATIC),
                new ElectricCar("A3", "Nissan", "Leaf", 2022, 30, 5, 40, 270),
                new Van("A4", "Ford", "Transit", 2022, 30, 12, 1200),
                new Van("A5", "Renault", "Kangoo", 2022, 30, 4, 600),
                new Motorcycle("A6", "Honda", "CB500F", 2022, 30, 471));

        double[] expected = {90, 99, 90, 135, 90, 90}; // 3 days at 30 EUR + type rules
        for (int i = 0; i < fleet.size(); i++) {
            assertEquals(expected[i], fleet.get(i).calculateRentalPrice(3), 0.001, fleet.get(i).getPlateNumber());
        }
    }

    @Test
    void depositInsuranceAndDriverAgeComeFromSubclass() {
        Vehicle bike = new Motorcycle("MC1", "Yamaha", "MT-09", 2023, 45, 889);
        Vehicle scooter = new Motorcycle("MC2", "Vespa", "Primavera", 2023, 20, 125);
        Vehicle van = new Van("V1", "Ford", "Transit", 2022, 60, 11, 1300);
        assertEquals(24, bike.getMinimumDriverAge());
        assertEquals(21, scooter.getMinimumDriverAge());
        assertEquals(23, van.getMinimumDriverAge());
        assertEquals(400, van.getDepositAmount());
        assertEquals(18, van.getInsuranceRatePerDay());
    }

    @Test
    void electricCarIsThirdLevelOfHierarchyAndChargeable() {
        ElectricCar ev = new ElectricCar("EV1", "Tesla", "Model 3", 2023, 70, 5, 60, 480);
        assertInstanceOf(Car.class, ev);
        assertInstanceOf(Vehicle.class, ev);
        assertInstanceOf(Chargeable.class, ev);
        assertEquals(Transmission.AUTOMATIC, ev.getTransmission());
        ev.setTransmission(Transmission.MANUAL);
        assertEquals(Transmission.AUTOMATIC, ev.getTransmission(), "an EV is always automatic");
    }

    @Test
    @DisplayName("Charging fee boundary: 80 % is free, 79 % is charged")
    void chargingFeeBoundary() {
        ElectricCar ev = new ElectricCar("EV1", "Tesla", "Model 3", 2023, 70, 5, 60, 480);
        assertEquals(0.0, ev.calculateChargingCost(80));
        assertEquals(60 * 0.21 * 0.35, ev.calculateChargingCost(79), 0.01);
        assertEquals(60 * 0.35, ev.calculateChargingCost(0), 0.01);
        assertThrows(ValidationException.class, () -> ev.calculateChargingCost(101));
        assertThrows(ValidationException.class, () -> ev.calculateChargingCost(-1));
    }

    @Test
    @DisplayName("Service becomes due exactly at the interval")
    void serviceDueBoundary() {
        Car car = new Car("S1", "Skoda", "Octavia", 2020, 33, 5, Transmission.MANUAL);
        car.setMileage(14_999);
        assertFalse(car.isServiceDue());
        assertEquals(1, car.getKmUntilService());
        car.registerMileage(15_000);
        assertTrue(car.isServiceDue());
        car.markServiced();
        assertFalse(car.isServiceDue());
    }

    @Test
    @DisplayName("Encapsulation: invalid values are rejected by setters")
    void invalidInputRejected() {
        Car car = new Car();
        assertThrows(ValidationException.class, () -> car.setDailyRate(-5));
        assertThrows(ValidationException.class, () -> car.setDailyRate(0));
        assertThrows(ValidationException.class, () -> car.setPlateNumber("A"));
        assertThrows(ValidationException.class, () -> car.setPlateNumber("ABC 12#"));
        assertThrows(ValidationException.class, () -> car.setSeats(12));
        assertThrows(ValidationException.class, () -> car.setProductionYear(1950));
        assertThrows(ValidationException.class, () -> car.calculateRentalPrice(0));
        car.setPlateNumber(" abc 123 ");
        assertEquals("ABC123", car.getPlateNumber());
    }

    @Test
    void mileageCannotGoBackwards() {
        Car car = new Car("M1", "VW", "Golf", 2022, 38, 5, Transmission.MANUAL);
        car.setMileage(1000);
        assertThrows(ValidationException.class, () -> car.registerMileage(999));
    }
}
