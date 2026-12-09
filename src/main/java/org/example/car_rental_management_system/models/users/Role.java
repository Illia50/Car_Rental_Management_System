package org.example.car_rental_management_system.models.users;

/**
 * Roles of the three access levels required by the assignment: administrator (top), staff - manager and
 * mechanic (middle) and customer (bottom).
 */
public enum Role {
    ADMIN("Administrator"),
    MANAGER("Manager"),
    MECHANIC("Mechanic"),
    CUSTOMER("Customer");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isStaff() {
        return this != CUSTOMER;
    }

    @Override
    public String toString() {
        return label;
    }
}
