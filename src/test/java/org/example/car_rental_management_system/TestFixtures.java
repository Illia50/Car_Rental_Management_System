package org.example.car_rental_management_system;

import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.models.users.Role;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.models.vehicles.Car;
import org.example.car_rental_management_system.models.vehicles.ElectricCar;
import org.example.car_rental_management_system.models.vehicles.Motorcycle;
import org.example.car_rental_management_system.models.vehicles.Transmission;
import org.example.car_rental_management_system.models.vehicles.Van;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Builds a fresh application context on a temporary SQLite file with a fixed "today". */
public final class TestFixtures {
    public static final LocalDate TODAY = LocalDate.of(2025, 6, 16);
    public static final Clock CLOCK = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private TestFixtures() {
    }

    public static AppContext context(Path dir) {
        AppContext ctx = new AppContext("jdbc:sqlite:" + dir.resolve("test.db"), CLOCK);
        ctx.initializeDatabase(false);
        return ctx;
    }

    public static User agent(AppContext ctx) {
        return ctx.getUserService().createStaff("Test", "Manager", Role.MANAGER);
    }

    public static Customer customer(AppContext ctx, String email, LocalDate birth, LocalDate licenseExpiry) {
        String license = "LT" + Math.abs(email.hashCode() % 10_000_000);
        return ctx.getCustomerRepository().save(new Customer("Test", "Customer", email, "+370 600 00000", birth,
                license, licenseExpiry));
    }

    public static Customer adult(AppContext ctx) {
        return customer(ctx, "adult@example.com", LocalDate.of(1990, 1, 1), LocalDate.of(2030, 1, 1));
    }

    public static Car car(AppContext ctx) {
        Car car = new Car("CAR001", "Toyota", "Corolla", 2022, 40, 5, Transmission.MANUAL);
        car.setMileage(10_000);
        car.setLastServiceMileage(10_000);
        return (Car) ctx.getVehicleRepository().save(car);
    }

    public static ElectricCar electric(AppContext ctx) {
        ElectricCar ev = new ElectricCar("EV0001", "Tesla", "Model 3", 2023, 70, 5, 60, 480);
        ev.setMileage(5_000);
        ev.setLastServiceMileage(5_000);
        return (ElectricCar) ctx.getVehicleRepository().save(ev);
    }

    public static Van van(AppContext ctx) {
        return (Van) ctx.getVehicleRepository().save(new Van("VAN001", "Ford", "Transit", 2021, 60, 11.5, 1300));
    }

    public static Motorcycle motorcycle(AppContext ctx) {
        return (Motorcycle) ctx.getVehicleRepository().save(new Motorcycle("MC0001", "Yamaha", "MT-09", 2023, 45, 889));
    }
}
