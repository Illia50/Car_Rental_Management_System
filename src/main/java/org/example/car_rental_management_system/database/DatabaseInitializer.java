package org.example.car_rental_management_system.database;

import org.example.car_rental_management_system.exceptions.DataAccessException;
import org.example.car_rental_management_system.interfaces.ConnectionFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * Creates the database tables from {@code schema.sql} (idempotent: uses CREATE TABLE IF NOT EXISTS).
 */
public class DatabaseInitializer {
    private static final Logger LOG = Logger.getLogger(DatabaseInitializer.class.getName());
    private final ConnectionFactory connectionFactory;

    public DatabaseInitializer(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public void createSchema() {
        String script = readSchema();
        try (Connection connection = connectionFactory.getConnection();
             Statement statement = connection.createStatement()) {
            for (String sql : script.split(";")) {
                String trimmed = stripComments(sql);
                if (!trimmed.isBlank()) {
                    statement.execute(trimmed);
                }
            }
            LOG.info("Database schema is ready.");
        } catch (SQLException e) {
            throw new DataAccessException("Could not create the database schema: " + e.getMessage(), e);
        }
    }

    private static String stripComments(String sql) {
        StringBuilder result = new StringBuilder();
        for (String line : sql.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                result.append(line).append('\n');
            }
        }
        return result.toString().trim();
    }

    private static String readSchema() {
        try (InputStream in = DatabaseInitializer.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new IllegalStateException("schema.sql not found on the classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read schema.sql", e);
        }
    }
}
