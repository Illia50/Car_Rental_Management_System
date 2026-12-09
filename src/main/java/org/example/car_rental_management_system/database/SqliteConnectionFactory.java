package org.example.car_rental_management_system.database;

import org.example.car_rental_management_system.exceptions.DataAccessException;
import org.example.car_rental_management_system.interfaces.ConnectionFactory;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.Supplier;

/**
 * Opens SQLite connections with foreign keys enabled.
 * Inside {@link #inTransaction} every repository call on the same thread shares one connection,
 * so several repositories can take part in one atomic operation.
 */
public class SqliteConnectionFactory implements ConnectionFactory {
    private final String jdbcUrl;
    private final ThreadLocal<Connection> transactionConnection = new ThreadLocal<>();

    public SqliteConnectionFactory(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    @Override
    public Connection getConnection() throws SQLException {
        Connection current = transactionConnection.get();
        if (current != null) {
            return nonClosing(current);
        }
        return openConnection();
    }

    private Connection openConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 3000");
        }
        return connection;
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        if (transactionConnection.get() != null) {
            return work.get(); // already inside a transaction: join it
        }
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            transactionConnection.set(connection);
            try {
                T result = work.get();
                connection.commit();
                return result;
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                transactionConnection.remove();
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database transaction failed: " + e.getMessage(), e);
        }
    }

    /** Wraps the shared transaction connection so that repositories' close() calls are ignored. */
    private static Connection nonClosing(Connection target) {
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if ("close".equals(method.getName())) {
                        return null;
                    }
                    try {
                        return method.invoke(target, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }
}
