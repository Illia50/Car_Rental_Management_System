package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.exceptions.BusinessRuleException;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import org.example.car_rental_management_system.models.vehicles.VehicleType;
import org.example.car_rental_management_system.repositories.RentalRepository;
import org.example.car_rental_management_system.repositories.VehicleRepository;

import java.util.List;

/** Fleet management: vehicle CRUD and status rules. */
public class VehicleService {
    private final VehicleRepository vehicleRepository;
    private final RentalRepository rentalRepository;

    public VehicleService(VehicleRepository vehicleRepository, RentalRepository rentalRepository) {
        this.vehicleRepository = vehicleRepository;
        this.rentalRepository = rentalRepository;
    }

    public List<Vehicle> findAll() {
        return vehicleRepository.findAll();
    }

    public List<Vehicle> search(String text, VehicleType type, VehicleStatus status) {
        return vehicleRepository.search(text, type, status);
    }

    /** Vehicles that can be offered for a new rental (not retired, not severely damaged is checked later). */
    public List<Vehicle> findRentable() {
        return vehicleRepository.findAll().stream().filter(v -> v.getStatus() != VehicleStatus.RETIRED).toList();
    }

    public List<Vehicle> findServiceDue() {
        return vehicleRepository.findAll().stream()
                .filter(v -> v.getStatus() != VehicleStatus.RETIRED && v.isServiceDue())
                .toList();
    }

    public Vehicle findById(int id) {
        return vehicleRepository.findById(id).orElseThrow(() -> new BusinessRuleException("Vehicle no longer exists."));
    }

    public Vehicle save(Vehicle vehicle) {
        if (vehicleRepository.existsByPlateNumber(vehicle.getPlateNumber(), vehicle.getId())) {
            throw new BusinessRuleException("A vehicle with plate number " + vehicle.getPlateNumber() + " already exists.");
        }
        if (vehicle.getId() == 0) {
            if (vehicle.getStatus() == VehicleStatus.RENTED) {
                throw new BusinessRuleException("A new vehicle cannot be marked as rented. Create a rental instead.");
            }
            return vehicleRepository.save(vehicle);
        }
        Vehicle existing = findById(vehicle.getId());
        if (existing.getType() != vehicle.getType()) {
            throw new BusinessRuleException("The vehicle type cannot be changed.");
        }
        boolean wasRented = existing.getStatus() == VehicleStatus.RENTED;
        boolean isRented = vehicle.getStatus() == VehicleStatus.RENTED;
        if (wasRented != isRented) {
            throw new BusinessRuleException("The 'Rented' status is controlled by rentals. Use pick-up / return instead.");
        }
        if (vehicle.getMileage() < existing.getMileage()) {
            throw new BusinessRuleException("Mileage cannot be decreased (current: " + existing.getMileage() + " km).");
        }
        return vehicleRepository.save(vehicle);
    }

    public void delete(int vehicleId) {
        if (rentalRepository.countByVehicle(vehicleId) > 0) {
            throw new BusinessRuleException("This vehicle has rental history and cannot be deleted. "
                    + "Set its status to 'Retired' instead.");
        }
        vehicleRepository.deleteById(vehicleId);
    }
}
