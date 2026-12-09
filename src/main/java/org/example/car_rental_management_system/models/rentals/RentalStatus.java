package org.example.car_rental_management_system.models.rentals;

import java.util.Set;

/**
 * Life cycle of a rental: RESERVED -> ACTIVE -> COMPLETED, or RESERVED/ACTIVE -> CANCELLED.
 * The allowed transitions are kept in one place so that no code path can skip a state.
 */
public enum RentalStatus {
    RESERVED("Reserved"),
    ACTIVE("Active"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String label;

    RentalStatus(String label) {
        this.label = label;
    }

    public Set<RentalStatus> allowedNext() {
        return switch (this) {
            case RESERVED -> Set.of(ACTIVE, CANCELLED);
            case ACTIVE -> Set.of(COMPLETED, CANCELLED);
            case COMPLETED, CANCELLED -> Set.of();
        };
    }

    public boolean canTransitionTo(RentalStatus next) {
        return allowedNext().contains(next);
    }

    public boolean isOpen() {
        return this == RESERVED || this == ACTIVE;
    }

    @Override
    public String toString() {
        return label;
    }
}
