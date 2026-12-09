package org.example.car_rental_management_system.repositories;

import org.example.car_rental_management_system.interfaces.Repository;
import org.example.car_rental_management_system.models.users.User;

import java.util.Optional;

public interface UserRepository extends Repository<User> {
    Optional<User> findByUsername(String username);

    Optional<User> findByCustomerId(int customerId);

    boolean existsByUsername(String username, int excludeId);
}
