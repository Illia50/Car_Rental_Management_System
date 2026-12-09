package org.example.car_rental_management_system.models.vehicles;

public enum Transmission {
    MANUAL("Manual"),
    AUTOMATIC("Automatic");

    private final String label;

    Transmission(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
