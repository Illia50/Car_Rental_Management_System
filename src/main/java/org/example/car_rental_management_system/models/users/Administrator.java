package org.example.car_rental_management_system.models.users;

/** Has access to every function, including user management. */
public class Administrator extends User {
    @Override
    public Role getRole() {
        return Role.ADMIN;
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
        return true;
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
    public boolean canManageUsers() {
        return true;
    }

    @Override
    public String describeAccess() {
        return "Everything, including user accounts";
    }
}
