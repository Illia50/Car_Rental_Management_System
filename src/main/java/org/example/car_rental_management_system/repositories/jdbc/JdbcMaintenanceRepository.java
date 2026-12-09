package org.example.car_rental_management_system.repositories.jdbc;

import org.example.car_rental_management_system.interfaces.ConnectionFactory;
import org.example.car_rental_management_system.models.maintenance.MaintenanceRecord;
import org.example.car_rental_management_system.models.maintenance.MaintenanceType;
import org.example.car_rental_management_system.repositories.MaintenanceRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcMaintenanceRepository extends JdbcRepositorySupport implements MaintenanceRepository {
    private static final String SELECT = """
            SELECT m.*, v.brand || ' ' || v.model || ' (' || v.plate_number || ')' AS vehicle_name,
                   u.full_name AS mechanic_name
            FROM maintenance_records m
            JOIN vehicles v ON v.id = m.vehicle_id
            LEFT JOIN users u ON u.id = m.mechanic_id
            """;
    private static final String ORDER = " ORDER BY (m.completed_date IS NOT NULL), (m.started_date IS NULL), m.scheduled_date DESC, m.id DESC";

    public JdbcMaintenanceRepository(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    @Override
    public Optional<MaintenanceRecord> findById(int id) {
        return queryOne(SELECT + " WHERE m.id = ?", this::map, id);
    }

    @Override
    public List<MaintenanceRecord> findAll() {
        return queryList(SELECT + ORDER, this::map);
    }

    @Override
    public List<MaintenanceRecord> search(String text, Boolean completed, MaintenanceType type) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (text != null && !text.isBlank()) {
            sql.append(" AND (lower(v.plate_number) LIKE ? OR lower(v.brand || ' ' || v.model) LIKE ?"
                    + " OR lower(m.description) LIKE ?)");
            params.add(like(text));
            params.add(like(text));
            params.add(like(text));
        }
        if (completed != null) {
            sql.append(completed ? " AND m.completed_date IS NOT NULL" : " AND m.completed_date IS NULL");
        }
        if (type != null) {
            sql.append(" AND m.maintenance_type = ?");
            params.add(type);
        }
        sql.append(ORDER);
        return queryList(sql.toString(), this::map, params.toArray());
    }

    @Override
    public long countInProgressByVehicle(int vehicleId) {
        return queryLong("SELECT COUNT(*) FROM maintenance_records WHERE vehicle_id = ?"
                + " AND started_date IS NOT NULL AND completed_date IS NULL", vehicleId);
    }

    @Override
    public MaintenanceRecord save(MaintenanceRecord m) {
        if (m.getId() == 0) {
            int id = executeInsert("""
                            INSERT INTO maintenance_records (vehicle_id, mechanic_id, maintenance_type, description,
                                                             scheduled_date, started_date, completed_date, cost,
                                                             mileage_at_service)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                    m.getVehicleId(), m.getMechanicId(), m.getType(), m.getDescription(), m.getScheduledDate(),
                    m.getStartedDate(), m.getCompletedDate(), m.getCost(), m.getMileageAtService());
            m.setId(id);
        } else {
            executeUpdate("""
                            UPDATE maintenance_records SET vehicle_id = ?, mechanic_id = ?, maintenance_type = ?,
                                   description = ?, scheduled_date = ?, started_date = ?, completed_date = ?,
                                   cost = ?, mileage_at_service = ?
                            WHERE id = ?""",
                    m.getVehicleId(), m.getMechanicId(), m.getType(), m.getDescription(), m.getScheduledDate(),
                    m.getStartedDate(), m.getCompletedDate(), m.getCost(), m.getMileageAtService(), m.getId());
        }
        return m;
    }

    @Override
    public void deleteById(int id) {
        executeUpdate("DELETE FROM maintenance_records WHERE id = ?", id);
    }

    @Override
    public long count() {
        return queryLong("SELECT COUNT(*) FROM maintenance_records");
    }

    private MaintenanceRecord map(ResultSet rs) throws SQLException {
        MaintenanceRecord m = new MaintenanceRecord();
        m.setId(rs.getInt("id"));
        m.setVehicleId(rs.getInt("vehicle_id"));
        m.setMechanicId(getNullableInt(rs, "mechanic_id"));
        m.setType(MaintenanceType.valueOf(rs.getString("maintenance_type")));
        m.setDescription(rs.getString("description"));
        m.setScheduledDate(getDate(rs, "scheduled_date"));
        m.setStartedDate(getDate(rs, "started_date"));
        m.setCompletedDate(getDate(rs, "completed_date"));
        m.setCost(rs.getDouble("cost"));
        m.setMileageAtService(getNullableInt(rs, "mileage_at_service"));
        m.setVehicleDisplayName(rs.getString("vehicle_name"));
        m.setMechanicName(rs.getString("mechanic_name"));
        return m;
    }
}
