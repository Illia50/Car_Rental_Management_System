package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.exceptions.BusinessRuleException;
import org.example.car_rental_management_system.interfaces.ConnectionFactory;
import org.example.car_rental_management_system.models.maintenance.MaintenanceRecord;
import org.example.car_rental_management_system.models.maintenance.MaintenanceType;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import org.example.car_rental_management_system.repositories.DamageRepository;
import org.example.car_rental_management_system.repositories.MaintenanceRepository;
import org.example.car_rental_management_system.repositories.VehicleRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** Workshop process: schedule work, start it (vehicle leaves the fleet), complete it (vehicle returns). */
public class MaintenanceService {
    private final ConnectionFactory transactions;
    private final MaintenanceRepository maintenanceRepository;
    private final VehicleRepository vehicleRepository;
    private final DamageRepository damageRepository;
    private final Clock clock;

    public MaintenanceService(ConnectionFactory transactions, MaintenanceRepository maintenanceRepository,
                              VehicleRepository vehicleRepository, DamageRepository damageRepository, Clock clock) {
        this.transactions = transactions;
        this.maintenanceRepository = maintenanceRepository;
        this.vehicleRepository = vehicleRepository;
        this.damageRepository = damageRepository;
        this.clock = clock;
    }

    public List<MaintenanceRecord> search(String text, Boolean completed, MaintenanceType type) {
        return maintenanceRepository.search(text, completed, type);
    }

    public MaintenanceRecord save(MaintenanceRecord record) {
        Vehicle vehicle = loadVehicle(record.getVehicleId());
        if (vehicle.getStatus() == VehicleStatus.RETIRED) {
            throw new BusinessRuleException(vehicle.getDisplayName() + " is retired.");
        }
        if (record.getId() != 0) {
            MaintenanceRecord existing = load(record.getId());
            if (existing.isCompleted()) {
                throw new BusinessRuleException("Completed maintenance records cannot be edited.");
            }
            if (existing.getVehicleId() != record.getVehicleId() && existing.isInProgress()) {
                throw new BusinessRuleException("The vehicle cannot be changed while work is in progress.");
            }
            record.setStartedDate(existing.getStartedDate());
        }
        return maintenanceRepository.save(record);
    }

    /** Takes the vehicle out of the rentable fleet while the work is done. */
    public void startWork(int recordId) {
        transactions.inTransaction(() -> {
            MaintenanceRecord record = load(recordId);
            Vehicle vehicle = loadVehicle(record.getVehicleId());
            if (vehicle.getStatus() == VehicleStatus.RENTED) {
                throw new BusinessRuleException(vehicle.getDisplayName() + " is rented. Start the work after it is returned.");
            }
            record.start(LocalDate.now(clock));
            maintenanceRepository.save(record);
            vehicleRepository.updateStatus(vehicle.getId(), VehicleStatus.MAINTENANCE);
        });
    }

    public void complete(int recordId, LocalDate completedDate, double cost) {
        transactions.inTransaction(() -> {
            MaintenanceRecord record = load(recordId);
            Vehicle vehicle = loadVehicle(record.getVehicleId());
            if (vehicle.getStatus() == VehicleStatus.RENTED) {
                throw new BusinessRuleException(vehicle.getDisplayName() + " is currently rented.");
            }
            record.complete(completedDate, cost, vehicle.getMileage());
            maintenanceRepository.save(record);
            if (record.getType().resetsServiceInterval()) {
                vehicle.markServiced();
            }
            if (vehicle.getStatus() == VehicleStatus.MAINTENANCE && canReturnToFleet(vehicle.getId())) {
                vehicle.setStatus(VehicleStatus.AVAILABLE);
            }
            vehicleRepository.save(vehicle);
        });
    }

    public void delete(int recordId) {
        transactions.inTransaction(() -> {
            MaintenanceRecord record = load(recordId);
            maintenanceRepository.deleteById(recordId);
            Vehicle vehicle = loadVehicle(record.getVehicleId());
            if (vehicle.getStatus() == VehicleStatus.MAINTENANCE && canReturnToFleet(vehicle.getId())) {
                vehicleRepository.updateStatus(vehicle.getId(), VehicleStatus.AVAILABLE);
            }
        });
    }

    private boolean canReturnToFleet(int vehicleId) {
        return maintenanceRepository.countInProgressByVehicle(vehicleId) == 0
                && damageRepository.countUnrepairedBlocking(vehicleId) == 0;
    }

    private MaintenanceRecord load(int id) {
        return maintenanceRepository.findById(id)
                .orElseThrow(() -> new BusinessRuleException("Maintenance record no longer exists."));
    }

    private Vehicle loadVehicle(int id) {
        return vehicleRepository.findById(id).orElseThrow(() -> new BusinessRuleException("Vehicle no longer exists."));
    }
}
