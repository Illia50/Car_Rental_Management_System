package org.example.car_rental_management_system.repositories;

import org.example.car_rental_management_system.interfaces.Repository;
import org.example.car_rental_management_system.models.customers.Customer;

import java.time.LocalDate;
import java.util.List;

public interface CustomerRepository extends Repository<Customer> {
    boolean existsByEmail(String email, int excludeId);

    boolean existsByLicenseNumber(String licenseNumber, int excludeId);

    /**
     * @param text          part of name, e-mail, phone or licence number (null = any)
     * @param licenseValid  true = valid licences only, false = expired only, null = all
     * @param today         reference date for licence validity
     */
    List<Customer> search(String text, Boolean licenseValid, LocalDate today);
}
