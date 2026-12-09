package org.example.car_rental_management_system.models.rentals;

import org.example.car_rental_management_system.exceptions.BusinessRuleException;
import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.util.Validator;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Rental agreement between a customer and the company for one vehicle.
 * Prices are copied into the agreement when it is created, so later tariff changes do not affect it.
 */
public class Rental {
    private int id;
    private int customerId;
    private int vehicleId;
    private int createdByUserId;
    private LocalDate startDate;
    private LocalDate plannedEndDate;
    private LocalDate actualReturnDate;
    private int startMileage;
    private Integer endMileage;
    private double dailyRate;
    private boolean withInsurance;
    private double deposit;
    private double plannedPrice;
    private double extraCharges;
    private Double finalPrice;
    private RentalStatus status = RentalStatus.RESERVED;

    // read-only information joined from other tables, used for display
    private String customerName;
    private String vehicleDisplayName;

    public long getPlannedDays() {
        return ChronoUnit.DAYS.between(startDate, plannedEndDate);
    }

    public boolean isOverdue(LocalDate today) {
        return status == RentalStatus.ACTIVE && today.isAfter(plannedEndDate);
    }

    public long getLateDays(LocalDate returnDate) {
        return Math.max(0, ChronoUnit.DAYS.between(plannedEndDate, returnDate));
    }

    /** Moves the rental to a new state, rejecting transitions the life cycle does not allow. */
    public void changeStatus(RentalStatus next) {
        if (!status.canTransitionTo(next)) {
            throw new BusinessRuleException("A " + status.toString().toLowerCase() + " rental cannot become "
                    + next.toString().toLowerCase() + ".");
        }
        this.status = next;
    }

    /** Closes the rental: records the return and the final amount to pay. */
    public void complete(LocalDate returnDate, int endMileage, double extraCharges) {
        if (returnDate.isBefore(startDate)) {
            throw new ValidationException("Return date cannot be before the start date (" + startDate + ").");
        }
        if (endMileage < startMileage) {
            throw new ValidationException("End mileage cannot be lower than start mileage (" + startMileage + " km).");
        }
        changeStatus(RentalStatus.COMPLETED);
        this.actualReturnDate = returnDate;
        this.endMileage = endMileage;
        this.extraCharges = Validator.requireNonNegative(extraCharges, "Extra charges");
        this.finalPrice = Math.round((plannedPrice + extraCharges) * 100.0) / 100.0;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getCustomerId() {
        return customerId;
    }

    public void setCustomerId(int customerId) {
        this.customerId = customerId;
    }

    public int getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(int vehicleId) {
        this.vehicleId = vehicleId;
    }

    public int getCreatedByUserId() {
        return createdByUserId;
    }

    public void setCreatedByUserId(int createdByUserId) {
        this.createdByUserId = createdByUserId;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getPlannedEndDate() {
        return plannedEndDate;
    }

    /** Sets both dates at once so the "end after start" rule can always be checked. */
    public void setPeriod(LocalDate startDate, LocalDate plannedEndDate) {
        Validator.requireNonNull(startDate, "Start date");
        Validator.requireNonNull(plannedEndDate, "End date");
        if (!plannedEndDate.isAfter(startDate)) {
            throw new ValidationException("End date must be after the start date.");
        }
        this.startDate = startDate;
        this.plannedEndDate = plannedEndDate;
    }

    public LocalDate getActualReturnDate() {
        return actualReturnDate;
    }

    public void setActualReturnDate(LocalDate actualReturnDate) {
        this.actualReturnDate = actualReturnDate;
    }

    public int getStartMileage() {
        return startMileage;
    }

    public void setStartMileage(int startMileage) {
        this.startMileage = startMileage;
    }

    public Integer getEndMileage() {
        return endMileage;
    }

    public void setEndMileage(Integer endMileage) {
        this.endMileage = endMileage;
    }

    public double getDailyRate() {
        return dailyRate;
    }

    public void setDailyRate(double dailyRate) {
        this.dailyRate = Validator.requirePositive(dailyRate, "Daily rate");
    }

    public boolean isWithInsurance() {
        return withInsurance;
    }

    public void setWithInsurance(boolean withInsurance) {
        this.withInsurance = withInsurance;
    }

    public double getDeposit() {
        return deposit;
    }

    public void setDeposit(double deposit) {
        this.deposit = Validator.requireNonNegative(deposit, "Deposit");
    }

    public double getPlannedPrice() {
        return plannedPrice;
    }

    public void setPlannedPrice(double plannedPrice) {
        this.plannedPrice = Validator.requireNonNegative(plannedPrice, "Price");
    }

    public double getExtraCharges() {
        return extraCharges;
    }

    public void setExtraCharges(double extraCharges) {
        this.extraCharges = extraCharges;
    }

    public Double getFinalPrice() {
        return finalPrice;
    }

    public void setFinalPrice(Double finalPrice) {
        this.finalPrice = finalPrice;
    }

    public RentalStatus getStatus() {
        return status;
    }

    /** Used only when loading from the database; business code uses {@link #changeStatus}. */
    public void setStatus(RentalStatus status) {
        this.status = Validator.requireNonNull(status, "Status");
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getVehicleDisplayName() {
        return vehicleDisplayName;
    }

    public void setVehicleDisplayName(String vehicleDisplayName) {
        this.vehicleDisplayName = vehicleDisplayName;
    }

    @Override
    public String toString() {
        return "#" + id + " " + customerName + " - " + vehicleDisplayName + " (" + startDate + " - " + plannedEndDate + ")";
    }
}
