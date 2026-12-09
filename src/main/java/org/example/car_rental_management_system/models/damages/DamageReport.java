package org.example.car_rental_management_system.models.damages;

import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.util.Validator;

import java.time.LocalDate;

/**
 * Damage found on a vehicle, optionally linked to the rental during which it happened.
 */
public class DamageReport {
    private int id;
    private int vehicleId;
    private Integer rentalId;
    private LocalDate reportedDate = LocalDate.now();
    private String description;
    private DamageSeverity severity = DamageSeverity.MINOR;
    private double repairCost;
    private boolean chargedToCustomer;
    private boolean repaired;

    // display only
    private String vehicleDisplayName;

    /** Amount the customer has to pay for this damage. */
    public double getChargeableAmount() {
        return chargedToCustomer ? repairCost : 0.0;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(int vehicleId) {
        if (vehicleId <= 0) {
            throw new ValidationException("Vehicle is required.");
        }
        this.vehicleId = vehicleId;
    }

    public Integer getRentalId() {
        return rentalId;
    }

    public void setRentalId(Integer rentalId) {
        this.rentalId = rentalId;
    }

    public LocalDate getReportedDate() {
        return reportedDate;
    }

    public void setReportedDate(LocalDate reportedDate) {
        this.reportedDate = Validator.requireNotAfter(reportedDate, LocalDate.now(), "Reported date");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = Validator.requireText(description, "Description", 300);
    }

    public DamageSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(DamageSeverity severity) {
        this.severity = Validator.requireNonNull(severity, "Severity");
    }

    public double getRepairCost() {
        return repairCost;
    }

    public void setRepairCost(double repairCost) {
        this.repairCost = Validator.requireRange(repairCost, 0, 100_000, "Repair cost");
    }

    public boolean isChargedToCustomer() {
        return chargedToCustomer;
    }

    public void setChargedToCustomer(boolean chargedToCustomer) {
        this.chargedToCustomer = chargedToCustomer;
    }

    public boolean isRepaired() {
        return repaired;
    }

    public void setRepaired(boolean repaired) {
        this.repaired = repaired;
    }

    public String getVehicleDisplayName() {
        return vehicleDisplayName;
    }

    public void setVehicleDisplayName(String vehicleDisplayName) {
        this.vehicleDisplayName = vehicleDisplayName;
    }
}
