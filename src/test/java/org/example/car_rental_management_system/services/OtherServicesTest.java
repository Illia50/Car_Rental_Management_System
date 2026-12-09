package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.TestFixtures;
import org.example.car_rental_management_system.exceptions.AuthenticationException;
import org.example.car_rental_management_system.exceptions.BusinessRuleException;
import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.models.maintenance.MaintenanceRecord;
import org.example.car_rental_management_system.models.maintenance.MaintenanceType;
import org.example.car_rental_management_system.models.reports.RevenueReportRow;
import org.example.car_rental_management_system.models.users.CustomerAccount;
import org.example.car_rental_management_system.models.users.Role;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.models.vehicles.Car;
import org.example.car_rental_management_system.models.vehicles.Transmission;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.example.car_rental_management_system.TestFixtures.TODAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OtherServicesTest {
    @TempDir
    Path dir;
    private AppContext ctx;

    @BeforeEach
    void setUp() {
        ctx = TestFixtures.context(dir);
    }

    @Test
    void loginIsFirstNameAndPasswordIsLastName() {
        User admin = ctx.getUserService().createStaff("Illia", "Odiichuk", Role.ADMIN);
        assertEquals("Illia", admin.getUsername());
        assertNotEquals("Odiichuk", admin.getPasswordHash(), "password must be hashed");
        assertEquals(Role.ADMIN, ctx.getAuthService().login("illia", "Odiichuk").getRole(), "login ignores case");
        assertThrows(AuthenticationException.class, () -> ctx.getAuthService().login("Illia", "odiichuk"));
        assertThrows(AuthenticationException.class, () -> ctx.getAuthService().login("nobody", "Odiichuk"));
        assertThrows(AuthenticationException.class, () -> ctx.getAuthService().login("", ""));

        // same first name: a number is added; accents are removed
        assertEquals("Illia2", ctx.getUserService().createStaff("Illia", "Melnyk", Role.MANAGER).getUsername());
        assertEquals("Sarunas", ctx.getUserService().createStaff("Šarūnas", "Kazlauskas", Role.MANAGER).getUsername());
        assertThrows(ValidationException.class, () -> ctx.getUserService().createStaff("", "Empty", Role.MANAGER));
        assertThrows(ValidationException.class, () -> ctx.getUserService().createStaff("Olha", "Pak", Role.CUSTOMER));
    }

    @Test
    void deactivatedAccountCannotLogIn() {
        ctx.getUserService().createStaff("Illia", "Odiichuk", Role.ADMIN);
        User manager = ctx.getUserService().createStaff("Oksana", "Hrytsenko", Role.MANAGER);
        ctx.getUserService().updateUser(manager.getId(), "Oksana", "Hrytsenko", Role.MANAGER, false);
        assertThrows(AuthenticationException.class, () -> ctx.getAuthService().login("Oksana", "Hrytsenko"));
    }

    @Test
    void registeringCustomerCreatesCustomerLogin() {
        Customer c = ctx.getCustomerService().save(new Customer("Andrii", "Kovalenko", "andrii@example.com",
                "+380 67 123 4567", LocalDate.of(1988, 1, 1), "BXA102345", LocalDate.of(2031, 1, 1)));
        User account = ctx.getAuthService().login("Andrii", "Kovalenko");
        assertEquals(Role.CUSTOMER, account.getRole());
        assertEquals(c.getId(), ((CustomerAccount) account).getCustomerId());
        assertFalse(account.canManageRentals());
        assertThrows(BusinessRuleException.class, () ->
                ctx.getUserService().updateUser(account.getId(), "Andrii", "Kovalenko", Role.MANAGER, true));

        ctx.getCustomerService().delete(c.getId());
        assertTrue(ctx.getUserService().findByCustomer(c.getId()).isEmpty(), "login is deleted with the customer");
    }

    @Test
    void userRulesProtectLastAdministrator() {
        User admin = ctx.getUserService().createStaff("Illia", "Odiichuk", Role.ADMIN);
        assertThrows(BusinessRuleException.class, () ->
                ctx.getUserService().updateUser(admin.getId(), "Illia", "Odiichuk", Role.MANAGER, true));
        assertThrows(BusinessRuleException.class, () ->
                ctx.getUserService().updateUser(admin.getId(), "Illia", "Odiichuk", Role.ADMIN, false));
        assertThrows(BusinessRuleException.class, () -> ctx.getUserService().deleteUser(admin.getId(), admin));
        // role change creates the right subclass and keeps login and password
        User manager = ctx.getUserService().createStaff("Vasyl", "Petrenko", Role.MECHANIC);
        assertEquals(List.of(manager.getId()),
                ctx.getUserService().findActiveByRole(Role.MECHANIC).stream().map(User::getId).toList());
        User nowAdmin = ctx.getUserService().updateUser(manager.getId(), "Vasyl", "Petrenko", Role.ADMIN, true);
        assertTrue(nowAdmin.canManageUsers());
        assertEquals(Role.ADMIN, ctx.getAuthService().login("Vasyl", "Petrenko").getRole());
        ctx.getUserService().resetPassword(nowAdmin.getId(), "Petrenko");
        assertEquals("Vasyl", ctx.getAuthService().login("Vasyl", "Petrenko").getUsername());
    }

    @Test
    void customerUniquenessAndDeletionRules() {
        Customer c = TestFixtures.adult(ctx);
        Customer duplicate = new Customer("X", "Y", "ADULT@example.com", "+370 611 11111", LocalDate.of(1991, 1, 1),
                "LT9999999", LocalDate.of(2030, 1, 1));
        assertThrows(BusinessRuleException.class, () -> ctx.getCustomerService().save(duplicate));

        Car car = TestFixtures.car(ctx);
        User agent = TestFixtures.agent(ctx);
        ctx.getRentalService().createRental(c.getId(), car.getId(), TODAY, TODAY.plusDays(1), false, agent);
        assertThrows(BusinessRuleException.class, () -> ctx.getCustomerService().delete(c.getId()));
    }

    @Test
    void customerSearchAndLicenceFilter() {
        TestFixtures.customer(ctx, "valid@example.com", LocalDate.of(1990, 1, 1), TODAY.plusYears(1));
        TestFixtures.customer(ctx, "expired@example.com", LocalDate.of(1990, 1, 1), TODAY.minusDays(1));
        assertEquals(2, ctx.getCustomerService().search(null, null).size());
        assertEquals("valid@example.com", ctx.getCustomerService().search(null, true).get(0).getEmail());
        assertEquals("expired@example.com", ctx.getCustomerService().search("EXPIRED", null).get(0).getEmail());
    }

    @Test
    void vehicleRules() {
        Car car = TestFixtures.car(ctx);
        Car copy = new Car("car001", "Other", "Car", 2020, 30, 5, Transmission.MANUAL);
        assertThrows(BusinessRuleException.class, () -> ctx.getVehicleService().save(copy), "duplicate plate");

        Vehicle edited = ctx.getVehicleService().findById(car.getId());
        edited.setMileage(5);
        assertThrows(BusinessRuleException.class, () -> ctx.getVehicleService().save(edited), "mileage decreased");

        Vehicle rented = ctx.getVehicleService().findById(car.getId());
        rented.setStatus(VehicleStatus.RENTED);
        assertThrows(BusinessRuleException.class, () -> ctx.getVehicleService().save(rented));

        ctx.getVehicleService().delete(car.getId());
        assertTrue(ctx.getVehicleRepository().findById(car.getId()).isEmpty());
    }

    @Test
    void maintenanceStartAndCompleteResetServiceCounter() {
        Car car = TestFixtures.car(ctx);
        car.registerMileage(26_000); // 16 000 km since service -> due
        ctx.getVehicleRepository().save(car);
        assertEquals(1, ctx.getVehicleService().findServiceDue().size());

        MaintenanceRecord m = new MaintenanceRecord();
        m.setVehicleId(car.getId());
        m.setType(MaintenanceType.SCHEDULED_SERVICE);
        m.setDescription("15 000 km service");
        m.setScheduledDate(TODAY);
        m = ctx.getMaintenanceService().save(m);

        ctx.getMaintenanceService().startWork(m.getId());
        assertEquals(VehicleStatus.MAINTENANCE, ctx.getVehicleService().findById(car.getId()).getStatus());
        int id = m.getId();
        assertThrows(BusinessRuleException.class, () -> ctx.getMaintenanceService().startWork(id));

        ctx.getMaintenanceService().complete(id, TODAY, 180);
        Vehicle after = ctx.getVehicleService().findById(car.getId());
        assertEquals(VehicleStatus.AVAILABLE, after.getStatus());
        assertFalse(after.isServiceDue());
        assertTrue(ctx.getVehicleService().findServiceDue().isEmpty());
        assertThrows(BusinessRuleException.class, () -> ctx.getMaintenanceService().complete(id, TODAY, 1));
    }

    @Test
    void revenueReportAggregatesCompletedRentals() {
        Customer c = TestFixtures.adult(ctx);
        Car car = TestFixtures.car(ctx);
        User agent = TestFixtures.agent(ctx);
        var rental = ctx.getRentalService().createRental(c.getId(), car.getId(), TODAY, TODAY.plusDays(2), false, agent);
        ctx.getRentalService().returnVehicle(rental.getId(), TODAY, 10_100, null); // returned same day

        List<RevenueReportRow> rows = ctx.getReportService().revenueByVehicleType(TODAY.minusDays(1), TODAY);
        assertEquals(1, rows.size());
        assertEquals("Car", rows.get(0).vehicleType());
        assertEquals(1, rows.get(0).rentals());
        assertEquals(80.0, rows.get(0).totalRevenue(), 0.001);
        assertTrue(ctx.getReportService().revenueByVehicleType(TODAY.plusDays(1), TODAY.plusDays(2)).isEmpty());
        assertThrows(ValidationException.class, () ->
                ctx.getReportService().revenueByVehicleType(TODAY, TODAY.minusDays(1)));
        assertEquals(80.0, ctx.getReportService().fleetPerformance(TODAY.minusDays(1), TODAY).get(0).net(), 0.001);
    }
}
