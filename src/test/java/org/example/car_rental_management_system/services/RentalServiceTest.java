package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.TestFixtures;
import org.example.car_rental_management_system.exceptions.BusinessRuleException;
import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.interfaces.RentalEventListener;
import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.models.damages.DamageReport;
import org.example.car_rental_management_system.models.damages.DamageSeverity;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.RentalStatus;
import org.example.car_rental_management_system.models.rentals.ReturnSummary;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.models.vehicles.Car;
import org.example.car_rental_management_system.models.vehicles.ElectricCar;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.example.car_rental_management_system.TestFixtures.TODAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Integration tests: real services + real SQLite database in a temporary folder. */
class RentalServiceTest {
    @TempDir
    Path dir;

    private AppContext ctx;
    private RentalService rentals;
    private User agent;
    private Customer customer;
    private Car car;

    @BeforeEach
    void setUp() {
        ctx = TestFixtures.context(dir);
        rentals = ctx.getRentalService();
        agent = TestFixtures.agent(ctx);
        customer = TestFixtures.adult(ctx);
        car = TestFixtures.car(ctx);
    }

    private Vehicle reload(Vehicle v) {
        return ctx.getVehicleRepository().findById(v.getId()).orElseThrow();
    }

    @Test
    @DisplayName("A rental starting today is active and the vehicle becomes rented")
    void rentalStartingTodayIsActive() {
        Rental r = rentals.createRental(customer.getId(), car.getId(), TODAY, TODAY.plusDays(3), false, agent);
        assertEquals(RentalStatus.ACTIVE, r.getStatus());
        assertEquals(120.0, r.getPlannedPrice(), 0.001);
        assertEquals(VehicleStatus.RENTED, reload(car).getStatus());
    }

    @Test
    void futureRentalIsReservationUntilPickUp() {
        Rental r = rentals.createRental(customer.getId(), car.getId(), TODAY.plusDays(2), TODAY.plusDays(5), true, agent);
        assertEquals(RentalStatus.RESERVED, r.getStatus());
        assertEquals(VehicleStatus.AVAILABLE, reload(car).getStatus());
        assertThrows(BusinessRuleException.class, () -> rentals.pickUp(r.getId()), "cannot pick up before start");
    }

    @Test
    @DisplayName("Overlapping bookings of the same vehicle are rejected")
    void overlappingBookingRejected() {
        rentals.createRental(customer.getId(), car.getId(), TODAY.plusDays(5), TODAY.plusDays(10), false, agent);
        Customer other = TestFixtures.customer(ctx, "other@example.com", LocalDate.of(1985, 3, 3), LocalDate.of(2031, 1, 1));
        assertThrows(BusinessRuleException.class, () ->
                rentals.createRental(other.getId(), car.getId(), TODAY.plusDays(9), TODAY.plusDays(12), false, agent));
        // touching periods are fine: returned on day 10, next customer picks up on day 10
        rentals.createRental(other.getId(), car.getId(), TODAY.plusDays(10), TODAY.plusDays(12), false, agent);
    }

    @Test
    void driverAgeDependsOnVehicleType() {
        Customer young = TestFixtures.customer(ctx, "young@example.com", TODAY.minusYears(22), LocalDate.of(2032, 1, 1));
        Vehicle bigBike = TestFixtures.motorcycle(ctx);   // 889 cc -> 24+
        BusinessRuleException e = assertThrows(BusinessRuleException.class, () ->
                rentals.createRental(young.getId(), bigBike.getId(), TODAY, TODAY.plusDays(2), false, agent));
        assertTrue(e.getMessage().contains("24"));
        rentals.createRental(young.getId(), car.getId(), TODAY, TODAY.plusDays(2), false, agent); // car -> 21+
    }

    @Test
    void licenceMustBeValidUntilTheEndOfRental() {
        Customer expiring = TestFixtures.customer(ctx, "exp@example.com", LocalDate.of(1980, 1, 1), TODAY.plusDays(2));
        assertThrows(BusinessRuleException.class, () ->
                rentals.createRental(expiring.getId(), car.getId(), TODAY, TODAY.plusDays(3), false, agent));
    }

    @Test
    void invalidPeriodsRejected() {
        assertThrows(ValidationException.class, () ->
                rentals.createRental(customer.getId(), car.getId(), TODAY.minusDays(1), TODAY.plusDays(2), false, agent));
        assertThrows(ValidationException.class, () ->
                rentals.createRental(customer.getId(), car.getId(), TODAY, TODAY, false, agent));
        assertThrows(ValidationException.class, () ->
                rentals.createRental(customer.getId(), car.getId(), TODAY, TODAY.plusDays(91), false, agent));
    }

    @Test
    @DisplayName("Return: late fee + extra km are added, vehicle is available again with new mileage")
    void returnCalculatesFinalPrice() {
        Rental r = activeRentalStartedDaysAgo(car, 5, 3); // planned 3 days, returned after 5
        ReturnSummary s = rentals.returnVehicle(r.getId(), TODAY, 10_000 + 1_600, null);

        assertEquals(2, s.lateDays());
        assertEquals(120.0, s.lateFee(), 0.001);           // 2 * 40 * 1.5
        assertEquals(100, s.extraKm());                     // 1600 - 5 * 300
        assertEquals(20.0, s.extraMileageFee(), 0.001);
        assertEquals(120.0 + 120.0 + 20.0, s.finalPrice(), 0.001);

        Vehicle after = reload(car);
        assertEquals(VehicleStatus.AVAILABLE, after.getStatus());
        assertEquals(11_600, after.getMileage());
        assertEquals(RentalStatus.COMPLETED, ctx.getRentalRepository().findById(r.getId()).orElseThrow().getStatus());
    }

    @Test
    void electricCarNeedsBatteryLevelAndPaysChargingFee() {
        ElectricCar ev = TestFixtures.electric(ctx);
        Rental r = activeRentalStartedDaysAgo(ev, 2, 2);
        assertThrows(ValidationException.class, () -> rentals.returnVehicle(r.getId(), TODAY, 5_200, null));
        ReturnSummary s = rentals.returnVehicle(r.getId(), TODAY, 5_200, 50);
        assertEquals(60 * 0.5 * 0.35, s.chargingFee(), 0.001);
    }

    @Test
    void chargedDamageIsAddedToFinalPriceAndSevereDamageBlocksVehicle() {
        Rental r = activeRentalStartedDaysAgo(car, 1, 1);
        DamageReport d = new DamageReport();
        d.setVehicleId(car.getId());
        d.setRentalId(r.getId());
        d.setReportedDate(TestFixtures.TODAY);
        d.setDescription("Broken headlight");
        d.setSeverity(DamageSeverity.SEVERE);
        d.setRepairCost(250);
        d.setChargedToCustomer(true);
        ctx.getDamageService().save(d);

        ReturnSummary s = rentals.returnVehicle(r.getId(), TODAY, 10_100, null);
        assertEquals(250.0, s.damageCharges(), 0.001);
        assertEquals(VehicleStatus.MAINTENANCE, reload(car).getStatus(), "severe damage keeps the car off the fleet");

        ctx.getDamageService().markRepaired(d.getId());
        assertEquals(VehicleStatus.AVAILABLE, reload(car).getStatus());
    }

    @Test
    @DisplayName("A failed return is rolled back completely (transaction)")
    void failedReturnIsRolledBack() {
        Rental r = activeRentalStartedDaysAgo(car, 2, 2);
        assertThrows(ValidationException.class, () -> rentals.returnVehicle(r.getId(), TODAY, 9_000, null));
        assertEquals(RentalStatus.ACTIVE, ctx.getRentalRepository().findById(r.getId()).orElseThrow().getStatus());
        assertEquals(VehicleStatus.RENTED, reload(car).getStatus());
        assertEquals(10_000, reload(car).getMileage());
    }

    @Test
    void serviceDueEventIsPublishedOnReturn() {
        List<Vehicle> notified = new ArrayList<>();
        ctx.getEvents().subscribe(new RentalEventListener() {
            @Override
            public void onServiceDue(Vehicle vehicle) {
                notified.add(vehicle);
            }
        });
        Rental r = activeRentalStartedDaysAgo(car, 50, 50);
        rentals.returnVehicle(r.getId(), TODAY, 10_000 + 15_000, null);
        assertEquals(1, notified.size());
        assertEquals(car.getId(), notified.get(0).getId());
    }

    @Test
    void cancelFreesVehicleAndOnlyCancelledRentalsCanBeDeleted() {
        Rental r = rentals.createRental(customer.getId(), car.getId(), TODAY, TODAY.plusDays(3), false, agent);
        assertThrows(BusinessRuleException.class, () -> rentals.delete(r.getId()));
        rentals.cancel(r.getId());
        assertEquals(VehicleStatus.AVAILABLE, reload(car).getStatus());
        assertThrows(BusinessRuleException.class, () -> rentals.cancel(r.getId()));
        rentals.delete(r.getId());
        assertTrue(ctx.getRentalRepository().findById(r.getId()).isEmpty());
    }

    @Test
    void reservationCanBeRescheduled() {
        Rental r = rentals.createRental(customer.getId(), car.getId(), TODAY.plusDays(1), TODAY.plusDays(3), false, agent);
        Rental changed = rentals.updateReservation(r.getId(), TODAY.plusDays(1), TODAY.plusDays(8), false);
        assertEquals(7, changed.getPlannedDays());
        assertEquals(40 * 7 * 0.9, changed.getPlannedPrice(), 0.001);
    }

    /** Inserts an ACTIVE rental that started in the past (bypassing the "no past start" rule). */
    private Rental activeRentalStartedDaysAgo(Vehicle v, int daysAgo, int plannedDays) {
        Rental r = new Rental();
        r.setCustomerId(customer.getId());
        r.setVehicleId(v.getId());
        r.setCreatedByUserId(agent.getId());
        LocalDate start = TODAY.minusDays(daysAgo);
        r.setPeriod(start, start.plusDays(plannedDays));
        r.setStartMileage(v.getMileage());
        r.setDailyRate(v.getDailyRate());
        r.setDeposit(v.getDepositAmount());
        r.setPlannedPrice(v.getDailyRate() * plannedDays);
        r.changeStatus(RentalStatus.ACTIVE);
        ctx.getRentalRepository().save(r);
        ctx.getVehicleRepository().updateStatus(v.getId(), VehicleStatus.RENTED);
        return r;
    }
}
