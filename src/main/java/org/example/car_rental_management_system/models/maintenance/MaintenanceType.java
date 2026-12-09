package org.example.car_rental_management_system.models.maintenance;

public enum MaintenanceType {
    SCHEDULED_SERVICE("Scheduled service"),
    OIL_CHANGE("Oil change"),
    TIRES("Tyres"),
    BRAKES("Brakes"),
    BATTERY_CHECK("Battery check"),
    INSPECTION("Technical inspection"),
    REPAIR("Repair");

    private final String label;

    MaintenanceType(String label) {
        this.label = label;
    }

    /** Only these types reset the service counter of a vehicle. */
    public boolean resetsServiceInterval() {
        return this == SCHEDULED_SERVICE || this == OIL_CHANGE;
    }

    @Override
    public String toString() {
        return label;
    }
}
