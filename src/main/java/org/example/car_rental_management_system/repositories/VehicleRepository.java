package org.example.car_rental_management_system.repositories;

import org.example.car_rental_management_system.interfaces.Repository;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import org.example.car_rental_management_system.models.vehicles.VehicleType;

import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends Repository<Vehicle> {
    Optional<Vehicle> findByPlateNumber(String plateNumber);

    boolean existsByPlateNumber(String plateNumber, int excludeId);

    List<Vehicle> findByStatus(VehicleStatus status);

    List<Vehicle> search(String text, VehicleType type, VehicleStatus status);

    void updateStatus(int vehicleId, VehicleStatus status);
}
