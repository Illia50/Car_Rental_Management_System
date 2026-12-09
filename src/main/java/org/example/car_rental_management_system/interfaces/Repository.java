package org.example.car_rental_management_system.interfaces;

import java.util.List;
import java.util.Optional;

/**
 * Generic data-access contract. Services depend on this abstraction (and its sub-interfaces),
 * never on the JDBC implementation (Dependency Inversion Principle).
 *
 * @param <T> entity type
 */
public interface Repository<T> {
    Optional<T> findById(int id);

    List<T> findAll();

    /** Inserts the entity when its id is 0, otherwise updates it. Returns the saved entity. */
    T save(T entity);

    void deleteById(int id);

    long count();
}
