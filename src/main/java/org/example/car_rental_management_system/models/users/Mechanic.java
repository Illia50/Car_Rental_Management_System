package org.example.car_rental_management_system.models.users;

/** Workshop employee (middle level, like the manager): maintenance records and damage repairs. */
public class Mechanic extends User {
    @Override
    public Role getRole() {
        return Role.MECHANIC;
    }

    @Override
    public boolean canManageFleet() {
        return false;
    }

    @Override
    public boolean canManageCustomers() {
        return false;
    }

    @Override
    public boolean canManageRentals() {
        return false;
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
        return false;
    }

    @Override
    public String describeAccess() {
        return "Maintenance jobs and damage reports; the fleet is read only";
    }
}
