package org.example.car_rental_management_system.interfaces;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;

/**
 * Supplies JDBC connections and runs work inside a database transaction.
 */
public interface ConnectionFactory {
    Connection getConnection() throws SQLException;

    /** Runs the work atomically: everything is committed, or everything is rolled back. */
    <T> T inTransaction(Supplier<T> work);

    default void inTransaction(Runnable work) {
        inTransaction(() -> {
            work.run();
            return null;
        });
    }
}
