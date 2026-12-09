package org.example.car_rental_management_system.repositories;

import org.example.car_rental_management_system.interfaces.Repository;
import org.example.car_rental_management_system.models.maintenance.MaintenanceRecord;
import org.example.car_rental_management_system.models.maintenance.MaintenanceType;

import java.util.List;

public interface MaintenanceRepository extends Repository<MaintenanceRecord> {
    List<MaintenanceRecord> search(String text, Boolean completed, MaintenanceType type);

    /** Work that has been started but not completed keeps the vehicle out of the fleet. */
    long countInProgressByVehicle(int vehicleId);
}
