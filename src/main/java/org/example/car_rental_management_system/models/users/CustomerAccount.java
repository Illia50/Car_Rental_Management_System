package org.example.car_rental_management_system.models.users;

/**
 * Lowest level: a customer who logs in to see the vehicle catalogue, their own profile and rentals.
 * The account is linked to exactly one row of the customers table.
 */
public class CustomerAccount extends User {
    private Integer customerId;

    @Override
    public Role getRole() {
        return Role.CUSTOMER;
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Integer customerId) {
        this.customerId = customerId;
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
        return false;
    }

    @Override
    public boolean canManageDamages() {
        return false;
    }

    @Override
    public boolean canViewReports() {
        return false;
    }

    @Override
    public boolean canViewOwnRentals() {
        return true;
    }

    @Override
    public String describeAccess() {
        return "Vehicle catalogue, own profile and own rentals (read only)";
    }
}
