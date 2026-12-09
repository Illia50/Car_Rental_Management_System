package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.exceptions.BusinessRuleException;
import org.example.car_rental_management_system.interfaces.ConnectionFactory;
import org.example.car_rental_management_system.models.damages.DamageReport;
import org.example.car_rental_management_system.models.damages.DamageSeverity;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.RentalStatus;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import org.example.car_rental_management_system.repositories.DamageRepository;
import org.example.car_rental_management_system.repositories.MaintenanceRepository;
import org.example.car_rental_management_system.repositories.RentalRepository;
import org.example.car_rental_management_system.repositories.VehicleRepository;

import java.util.List;

/** Damage reporting. Severe damage blocks the vehicle until it is repaired. */
public class DamageService {
    private final ConnectionFactory transactions;
    private final DamageRepository damageRepository;
    private final VehicleRepository vehicleRepository;
    private final RentalRepository rentalRepository;
    private final MaintenanceRepository maintenanceRepository;

    public DamageService(ConnectionFactory transactions, DamageRepository damageRepository,
                         VehicleRepository vehicleRepository, RentalRepository rentalRepository,
                         MaintenanceRepository maintenanceRepository) {
        this.transactions = transactions;
        this.damageRepository = damageRepository;
        this.vehicleRepository = vehicleRepository;
        this.rentalRepository = rentalRepository;
        this.maintenanceRepository = maintenanceRepository;
    }

    public List<DamageReport> search(String text, DamageSeverity severity, Boolean repaired) {
        return damageRepository.search(text, severity, repaired);
    }

    public DamageReport save(DamageReport report) {
        return transactions.inTransaction(() -> {
            Vehicle vehicle = vehicleRepository.findById(report.getVehicleId())
                    .orElseThrow(() -> new BusinessRuleException("Vehicle no longer exists."));
            if (report.getRentalId() != null) {
                Rental rental = rentalRepository.findById(report.getRentalId())
                        .orElseThrow(() -> new BusinessRuleException("Rental no longer exists."));
                if (rental.getVehicleId() != vehicle.getId()) {
                    throw new BusinessRuleException("The selected rental belongs to another vehicle.");
                }
                if (rental.getStatus() == RentalStatus.COMPLETED && report.isChargedToCustomer() && report.getId() == 0) {
                    throw new BusinessRuleException("Rental #" + rental.getId() + " is already closed, so the customer "
                            + "cannot be charged through it. Record the damage without charging.");
                }
            } else if (report.isChargedToCustomer()) {
                throw new BusinessRuleException("Select the rental to charge the customer for this damage.");
            }
            damageRepository.save(report);
            if (!report.isRepaired() && report.getSeverity().blocksRental() && vehicle.isAvailable()) {
                vehicleRepository.updateStatus(vehicle.getId(), VehicleStatus.MAINTENANCE);
            }
            return report;
        });
    }

    public void markRepaired(int damageId) {
        transactions.inTransaction(() -> {
            DamageReport report = damageRepository.findById(damageId)
                    .orElseThrow(() -> new BusinessRuleException("Damage report no longer exists."));
            if (report.isRepaired()) {
                throw new BusinessRuleException("This damage is already marked as repaired.");
            }
            report.setRepaired(true);
            damageRepository.save(report);
            releaseVehicleIfPossible(report.getVehicleId());
        });
    }

    public void delete(int damageId) {
        transactions.inTransaction(() -> {
            DamageReport report = damageRepository.findById(damageId)
                    .orElseThrow(() -> new BusinessRuleException("Damage report no longer exists."));
            damageRepository.deleteById(damageId);
            releaseVehicleIfPossible(report.getVehicleId());
        });
    }

    private void releaseVehicleIfPossible(int vehicleId) {
        vehicleRepository.findById(vehicleId).ifPresent(vehicle -> {
            if (vehicle.getStatus() == VehicleStatus.MAINTENANCE
                    && damageRepository.countUnrepairedBlocking(vehicleId) == 0
                    && maintenanceRepository.countInProgressByVehicle(vehicleId) == 0) {
                vehicleRepository.updateStatus(vehicleId, VehicleStatus.AVAILABLE);
            }
        });
    }
}
