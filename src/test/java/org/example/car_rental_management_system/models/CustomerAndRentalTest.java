package org.example.car_rental_management_system.models;

import org.example.car_rental_management_system.exceptions.BusinessRuleException;
import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.RentalStatus;
import org.example.car_rental_management_system.models.users.Mechanic;
import org.example.car_rental_management_system.models.users.Role;
import org.example.car_rental_management_system.models.users.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerAndRentalTest {

    @Test
    void customerValidatesContactData() {
        Customer c = new Customer();
        assertThrows(ValidationException.class, () -> c.setEmail("not-an-email"));
        assertThrows(ValidationException.class, () -> c.setEmail(""));
        assertThrows(ValidationException.class, () -> c.setPhone("abc"));
        assertThrows(ValidationException.class, () -> c.setDateOfBirth(LocalDate.now().minusYears(17)));
        assertThrows(ValidationException.class, () -> c.setDateOfBirth(LocalDate.now().plusDays(1)));
        c.setEmail("Andrii.K@Example.com");
        assertEquals("andrii.k@example.com", c.getEmail());
    }

    @Test
    void licenceValidOnExpiryDayButNotAfter() {
        Customer c = new Customer("A", "B", "a@b.lt", "+370 600 00000", LocalDate.of(1990, 1, 1), "LT12345",
                LocalDate.of(2025, 7, 1));
        assertTrue(c.isLicenseValidOn(LocalDate.of(2025, 7, 1)));
        assertFalse(c.isLicenseValidOn(LocalDate.of(2025, 7, 2)));
        assertEquals(35, c.getAgeOn(LocalDate.of(2025, 6, 16)));
    }

    @Test
    void rentalLifeCycleOnlyAllowsValidTransitions() {
        Rental r = new Rental();
        r.setPeriod(LocalDate.of(2025, 6, 1), LocalDate.of(2025, 6, 5));
        assertEquals(RentalStatus.RESERVED, r.getStatus());
        assertThrows(BusinessRuleException.class, () -> r.changeStatus(RentalStatus.COMPLETED));
        r.changeStatus(RentalStatus.ACTIVE);
        r.changeStatus(RentalStatus.CANCELLED);
        assertThrows(BusinessRuleException.class, () -> r.changeStatus(RentalStatus.ACTIVE));
    }

    @Test
    void rentalPeriodMustEndAfterStart() {
        Rental r = new Rental();
        assertThrows(ValidationException.class, () -> r.setPeriod(LocalDate.of(2025, 6, 5), LocalDate.of(2025, 6, 5)));
        assertThrows(ValidationException.class, () -> r.setPeriod(LocalDate.of(2025, 6, 5), LocalDate.of(2025, 6, 1)));
    }

    @Test
    void overdueAndLateDays() {
        Rental r = new Rental();
        r.setPeriod(LocalDate.of(2025, 6, 1), LocalDate.of(2025, 6, 5));
        r.changeStatus(RentalStatus.ACTIVE);
        assertFalse(r.isOverdue(LocalDate.of(2025, 6, 5)));
        assertTrue(r.isOverdue(LocalDate.of(2025, 6, 6)));
        assertEquals(0, r.getLateDays(LocalDate.of(2025, 6, 4)));
        assertEquals(2, r.getLateDays(LocalDate.of(2025, 6, 7)));
    }

    @Test
    void userPermissionsArePolymorphic() {
        User admin = User.forRole(Role.ADMIN);
        User manager = User.forRole(Role.MANAGER);
        User mechanic = User.forRole(Role.MECHANIC);
        User customer = User.forRole(Role.CUSTOMER);
        assertTrue(mechanic instanceof Mechanic && mechanic.getRole().isStaff());
        assertTrue(mechanic.canManageMaintenance() && mechanic.canManageDamages());
        assertFalse(mechanic.canManageFleet() || mechanic.canManageRentals() || mechanic.canManageUsers());
        assertFalse(manager.canManageMaintenance());
        assertTrue(admin.canManageMaintenance());
        assertTrue(admin.canManageUsers() && admin.canManageFleet());
        assertTrue(manager.canManageFleet() && manager.canManageRentals() && !manager.canManageUsers());
        assertTrue(customer.canViewOwnRentals() && !customer.canManageRentals() && !customer.canViewReports()
                && !customer.canManageCustomers());
        assertNotEquals(admin.describeAccess(), customer.describeAccess());
    }
}
