package org.example.car_rental_management_system.repositories;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.TestFixtures;
import org.example.car_rental_management_system.exceptions.ConstraintViolationException;
import org.example.car_rental_management_system.exceptions.DataAccessException;
import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.models.vehicles.ElectricCar;
import org.example.car_rental_management_system.models.vehicles.Motorcycle;
import org.example.car_rental_management_system.models.vehicles.Van;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import org.example.car_rental_management_system.models.vehicles.VehicleType;
import org.example.car_rental_management_system.repositories.jdbc.JdbcCustomerRepository;
import org.example.car_rental_management_system.repositories.jdbc.JdbcVehicleRepository;
import org.example.car_rental_management_system.database.SqliteConnectionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcRepositoryTest {
    @TempDir
    Path dir;
    private AppContext ctx;
    private VehicleRepository vehicles;

    @BeforeEach
    void setUp() {
        ctx = TestFixtures.context(dir);
        vehicles = ctx.getVehicleRepository();
    }

    @Test
    void eachSubclassIsStoredAndLoadedWithItsOwnFields() {
        int ev = TestFixtures.electric(ctx).getId();
        int van = TestFixtures.van(ctx).getId();
        int bike = TestFixtures.motorcycle(ctx).getId();

        ElectricCar loadedEv = assertInstanceOf(ElectricCar.class, vehicles.findById(ev).orElseThrow());
        assertEquals(60.0, loadedEv.getBatteryCapacityKwh());
        assertEquals(480, loadedEv.getRangeKm());
        assertEquals(5, loadedEv.getSeats());
        assertEquals(11.5, assertInstanceOf(Van.class, vehicles.findById(van).orElseThrow()).getCargoVolumeM3());
        assertEquals(889, assertInstanceOf(Motorcycle.class, vehicles.findById(bike).orElseThrow()).getEngineCc());
        assertEquals(3, vehicles.count());
    }

    @Test
    void updateChangesBothVehicleAndDetailTables() {
        ElectricCar ev = TestFixtures.electric(ctx);
        ev.setRangeKm(500);
        ev.setDailyRate(75);
        vehicles.save(ev);
        ElectricCar loaded = (ElectricCar) vehicles.findById(ev.getId()).orElseThrow();
        assertEquals(500, loaded.getRangeKm());
        assertEquals(75.0, loaded.getDailyRate());
    }

    @Test
    void searchFiltersByTextTypeAndStatus() {
        TestFixtures.car(ctx);
        TestFixtures.van(ctx);
        Vehicle bike = TestFixtures.motorcycle(ctx);
        vehicles.updateStatus(bike.getId(), VehicleStatus.MAINTENANCE);

        assertEquals(1, vehicles.search("toyo", null, null).size());
        assertEquals(1, vehicles.search(null, VehicleType.VAN, null).size());
        assertEquals(1, vehicles.search(null, null, VehicleStatus.MAINTENANCE).size());
        assertEquals(0, vehicles.search("ford", VehicleType.CAR, null).size());
        assertEquals(3, vehicles.search("", null, null).size());
    }

    @Test
    void deletingVehicleCascadesToDetailTables() {
        Vehicle van = TestFixtures.van(ctx);
        vehicles.deleteById(van.getId());
        assertTrue(vehicles.findById(van.getId()).isEmpty());
        assertEquals(0, vehicles.count());
    }

    @Test
    void databaseConstraintsAreEnforced() {
        TestFixtures.car(ctx);
        // UNIQUE plate number, bypassing the service check
        assertThrows(ConstraintViolationException.class, () -> vehicles.save(
                new Van("CAR001", "Ford", "Transit", 2021, 60, 8, 1000)));

        // FOREIGN KEY: customer with a rental cannot be deleted at database level
        Customer c = TestFixtures.adult(ctx);
        Vehicle car = vehicles.findByPlateNumber("CAR001").orElseThrow();
        ctx.getRentalService().createRental(c.getId(), car.getId(), TestFixtures.TODAY,
                TestFixtures.TODAY.plusDays(1), false, TestFixtures.agent(ctx));
        assertThrows(ConstraintViolationException.class, () -> ctx.getCustomerRepository().deleteById(c.getId()));
    }

    @Test
    void failedSaveInsideTransactionLeavesNoHalfWrittenVehicle() {
        TestFixtures.car(ctx);
        long before = vehicles.count();
        assertThrows(ConstraintViolationException.class, () -> vehicles.save(
                new Motorcycle("CAR001", "Honda", "CB", 2022, 30, 500)));
        assertEquals(before, vehicles.count());
    }

    @Test
    void unreachableDatabaseIsReportedAsDataAccessException() {
        SqliteConnectionFactory broken = new SqliteConnectionFactory(
                "jdbc:sqlite:" + dir.resolve("missing-folder/sub/db.sqlite"));
        JdbcCustomerRepository repo = new JdbcCustomerRepository(broken);
        assertThrows(DataAccessException.class, repo::findAll);
        assertThrows(DataAccessException.class, () -> new JdbcVehicleRepository(broken).count());
        assertThrows(DataAccessException.class, () -> repo.save(new Customer("A", "B", "a@b.lt", "+370 600 00000",
                LocalDate.of(1990, 1, 1), "LT12345", LocalDate.of(2030, 1, 1))));
    }
}
