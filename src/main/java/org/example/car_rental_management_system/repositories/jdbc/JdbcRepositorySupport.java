package org.example.car_rental_management_system.repositories.jdbc;

import org.example.car_rental_management_system.exceptions.ConstraintViolationException;
import org.example.car_rental_management_system.exceptions.DataAccessException;
import org.example.car_rental_management_system.interfaces.ConnectionFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Shared JDBC plumbing for all repositories: opening connections, binding parameters
 * and translating {@link SQLException} into the application's own exceptions.
 * Every query uses {@link PreparedStatement} parameters, never string concatenation of values.
 */
public abstract class JdbcRepositorySupport {
    private static final int SQLITE_CONSTRAINT = 19;

    protected final ConnectionFactory connectionFactory;

    protected JdbcRepositorySupport(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @FunctionalInterface
    protected interface RowMapper<R> {
        R map(ResultSet rs) throws SQLException;
    }

    protected <R> List<R> queryList(String sql, RowMapper<R> mapper, Object... params) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<R> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapper.map(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw translate("read data", e);
        }
    }

    protected <R> Optional<R> queryOne(String sql, RowMapper<R> mapper, Object... params) {
        List<R> rows = queryList(sql, mapper, params);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    protected long queryLong(String sql, Object... params) {
        return queryOne(sql, rs -> rs.getLong(1), params).orElse(0L);
    }

    protected int executeUpdate(String sql, Object... params) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw translate("save data", e);
        }
    }

    /** Executes an INSERT and returns the generated primary key. */
    protected int executeInsert(String sql, Object... params) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("No generated key returned");
        } catch (SQLException e) {
            throw translate("save data", e);
        }
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            int index = i + 1;
            if (value == null) {
                ps.setObject(index, null);
            } else if (value instanceof LocalDate date) {
                ps.setString(index, date.toString());
            } else if (value instanceof Boolean flag) {
                ps.setInt(index, flag ? 1 : 0);
            } else if (value instanceof Enum<?> e) {
                ps.setString(index, e.name());
            } else {
                ps.setObject(index, value);
            }
        }
    }

    private static DataAccessException translate(String action, SQLException e) {
        if (e.getErrorCode() == SQLITE_CONSTRAINT || String.valueOf(e.getMessage()).contains("CONSTRAINT")) {
            return new ConstraintViolationException("The database rejected the change: " + e.getMessage(), e);
        }
        return new DataAccessException("Could not " + action + ": " + e.getMessage(), e);
    }

    // ---------- ResultSet helpers ----------

    protected static LocalDate getDate(ResultSet rs, String column) throws SQLException {
        String value = rs.getString(column);
        return value == null ? null : LocalDate.parse(value);
    }

    protected static Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    protected static Double getNullableDouble(ResultSet rs, String column) throws SQLException {
        double value = rs.getDouble(column);
        return rs.wasNull() ? null : value;
    }

    protected static String like(String text) {
        return "%" + (text == null ? "" : text.trim().toLowerCase()) + "%";
    }
}
