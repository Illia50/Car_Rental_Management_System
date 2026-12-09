package org.example.car_rental_management_system.repositories;

import org.example.car_rental_management_system.interfaces.Repository;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.RentalFilter;

import java.time.LocalDate;
import java.util.List;

public interface RentalRepository extends Repository<Rental> {
    List<Rental> search(RentalFilter filter);

    /** True when the vehicle has an open (reserved/active) rental overlapping the given period. */
    boolean existsOverlapping(int vehicleId, LocalDate start, LocalDate end, int excludeRentalId);

    long countByVehicle(int vehicleId);

    long countByCustomer(int customerId);

    long countOpenByCustomer(int customerId);

    long countByUser(int userId);

    List<Rental> findByVehicle(int vehicleId);

    List<Rental> findByCustomer(int customerId);
}
