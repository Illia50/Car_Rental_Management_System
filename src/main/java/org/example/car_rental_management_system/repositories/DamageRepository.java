package org.example.car_rental_management_system.repositories;

import org.example.car_rental_management_system.interfaces.Repository;
import org.example.car_rental_management_system.models.damages.DamageReport;
import org.example.car_rental_management_system.models.damages.DamageSeverity;

import java.util.List;

public interface DamageRepository extends Repository<DamageReport> {
    List<DamageReport> search(String text, DamageSeverity severity, Boolean repaired);

    List<DamageReport> findByRental(int rentalId);

    long countUnrepairedBlocking(int vehicleId);
}
