package org.example.car_rental_management_system.models.damages;

public enum DamageSeverity {
    MINOR("Minor"),
    MODERATE("Moderate"),
    SEVERE("Severe");

    private final String label;

    DamageSeverity(String label) {
        this.label = label;
    }

    /** A severely damaged vehicle must not be rented until it is repaired. */
    public boolean blocksRental() {
        return this == SEVERE;
    }

    @Override
    public String toString() {
        return label;
    }
}
