package org.example.car_rental_management_system.models.users;

/**
 * Middle level: manages the fleet and prices, customers, rentals, damage reports and reports.
 * Cannot manage user accounts or maintenance (that is the mechanic's work).
 */
public class Manager extends User {
    @Override
    public Role getRole() {
        return Role.MANAGER;
    }

    @Override
    public boolean canManageFleet() {
        return true;
    }

    @Override
    public boolean canManageCustomers() {
        return true;
    }

    @Override
    public boolean canManageRentals() {
        return true;
    }

    @Override
    public boolean canManageMaintenance() {
        return false;
    }

    @Override
    public boolean canManageDamages() {
        return true;
    }

    @Override
    public boolean canViewReports() {
        return true;
    }

    @Override
    public String describeAccess() {
        return "Fleet and prices, customers, rentals, damages and reports";
    }
}
