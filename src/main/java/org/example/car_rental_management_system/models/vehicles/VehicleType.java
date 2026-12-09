package org.example.car_rental_management_system.models.vehicles;

public enum VehicleType {
    CAR("Car"),
    ELECTRIC_CAR("Electric car"),
    VAN("Van"),
    MOTORCYCLE("Motorcycle");

    private final String label;

    VehicleType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Factory method: creates an empty vehicle object of this type. */
    public Vehicle newInstance() {
        return switch (this) {
            case CAR -> new Car();
            case ELECTRIC_CAR -> new ElectricCar();
            case VAN -> new Van();
            case MOTORCYCLE -> new Motorcycle();
        };
    }

    @Override
    public String toString() {
        return label;
    }
}
