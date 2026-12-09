package org.example.car_rental_management_system.models.maintenance;

import org.example.car_rental_management_system.exceptions.BusinessRuleException;
import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.util.Validator;

import java.time.LocalDate;

/**
 * Planned or completed technical work on a vehicle.
 */
public class MaintenanceRecord {
    private int id;
    private int vehicleId;
    private Integer mechanicId;
    private MaintenanceType type = MaintenanceType.SCHEDULED_SERVICE;
    private String description;
    private LocalDate scheduledDate;
    private LocalDate startedDate;
    private LocalDate completedDate;
    private double cost;
    private Integer mileageAtService;

    // display only
    private String vehicleDisplayName;
    private String mechanicName;

    public boolean isCompleted() {
        return completedDate != null;
    }

    public boolean isInProgress() {
        return startedDate != null && completedDate == null;
    }

    public String getStatusLabel() {
        if (isCompleted()) {
            return "Completed";
        }
        return isInProgress() ? "In progress" : "Scheduled";
    }

    public void start(LocalDate date) {
        if (isCompleted() || isInProgress()) {
            throw new BusinessRuleException("This work has already been started.");
        }
        if (date.isBefore(scheduledDate)) {
            throw new BusinessRuleException("This work is scheduled for " + scheduledDate + ".");
        }
        this.startedDate = date;
    }

    public void complete(LocalDate date, double finalCost, int mileage) {
        if (isCompleted()) {
            throw new BusinessRuleException("This maintenance record is already completed.");
        }
        Validator.requireNonNull(date, "Completion date");
        if (date.isBefore(scheduledDate)) {
            throw new ValidationException("Completion date cannot be before the scheduled date (" + scheduledDate + ").");
        }
        Validator.requireNotAfter(date, LocalDate.now(), "Completion date");
        this.cost = Validator.requireNonNegative(finalCost, "Cost");
        if (startedDate == null) {
            startedDate = date;
        }
        this.completedDate = date;
        this.mileageAtService = mileage;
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

    public Integer getMechanicId() {
        return mechanicId;
    }

    public void setMechanicId(Integer mechanicId) {
        this.mechanicId = mechanicId;
    }

    public MaintenanceType getType() {
        return type;
    }

    public void setType(MaintenanceType type) {
        this.type = Validator.requireNonNull(type, "Maintenance type");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = Validator.requireText(description, "Description", 300);
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public void setScheduledDate(LocalDate scheduledDate) {
        this.scheduledDate = Validator.requireNonNull(scheduledDate, "Scheduled date");
    }

    public LocalDate getStartedDate() {
        return startedDate;
    }

    public void setStartedDate(LocalDate startedDate) {
        this.startedDate = startedDate;
    }

    public LocalDate getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(LocalDate completedDate) {
        this.completedDate = completedDate;
    }

    public double getCost() {
        return cost;
    }

    public void setCost(double cost) {
        this.cost = Validator.requireNonNegative(cost, "Cost");
    }

    public Integer getMileageAtService() {
        return mileageAtService;
    }

    public void setMileageAtService(Integer mileageAtService) {
        this.mileageAtService = mileageAtService;
    }

    public String getVehicleDisplayName() {
        return vehicleDisplayName;
    }

    public void setVehicleDisplayName(String vehicleDisplayName) {
        this.vehicleDisplayName = vehicleDisplayName;
    }

    public String getMechanicName() {
        return mechanicName;
    }

    public void setMechanicName(String mechanicName) {
        this.mechanicName = mechanicName;
    }
}
