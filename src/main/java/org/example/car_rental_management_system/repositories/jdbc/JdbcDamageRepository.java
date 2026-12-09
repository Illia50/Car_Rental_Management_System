package org.example.car_rental_management_system.repositories.jdbc;

import org.example.car_rental_management_system.interfaces.ConnectionFactory;
import org.example.car_rental_management_system.models.damages.DamageReport;
import org.example.car_rental_management_system.models.damages.DamageSeverity;
import org.example.car_rental_management_system.repositories.DamageRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcDamageRepository extends JdbcRepositorySupport implements DamageRepository {
    private static final String SELECT = """
            SELECT d.*, v.brand || ' ' || v.model || ' (' || v.plate_number || ')' AS vehicle_name
            FROM damage_reports d
            JOIN vehicles v ON v.id = d.vehicle_id
            """;
    private static final String ORDER = " ORDER BY d.repaired, d.reported_date DESC, d.id DESC";

    public JdbcDamageRepository(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    @Override
    public Optional<DamageReport> findById(int id) {
        return queryOne(SELECT + " WHERE d.id = ?", this::map, id);
    }

    @Override
    public List<DamageReport> findAll() {
        return queryList(SELECT + ORDER, this::map);
    }

    @Override
    public List<DamageReport> search(String text, DamageSeverity severity, Boolean repaired) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (text != null && !text.isBlank()) {
            sql.append(" AND (lower(v.plate_number) LIKE ? OR lower(v.brand || ' ' || v.model) LIKE ?"
                    + " OR lower(d.description) LIKE ?)");
            params.add(like(text));
            params.add(like(text));
            params.add(like(text));
        }
        if (severity != null) {
            sql.append(" AND d.severity = ?");
            params.add(severity);
        }
        if (repaired != null) {
            sql.append(" AND d.repaired = ?");
            params.add(repaired);
        }
        sql.append(ORDER);
        return queryList(sql.toString(), this::map, params.toArray());
    }

    @Override
    public List<DamageReport> findByRental(int rentalId) {
        return queryList(SELECT + " WHERE d.rental_id = ?" + ORDER, this::map, rentalId);
    }

    @Override
    public long countUnrepairedBlocking(int vehicleId) {
        return queryLong("SELECT COUNT(*) FROM damage_reports WHERE vehicle_id = ? AND severity = 'SEVERE'"
                + " AND repaired = 0", vehicleId);
    }

    @Override
    public DamageReport save(DamageReport d) {
        if (d.getId() == 0) {
            int id = executeInsert("""
                            INSERT INTO damage_reports (vehicle_id, rental_id, reported_date, description, severity,
                                                        repair_cost, charged_to_customer, repaired)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?)""",
                    d.getVehicleId(), d.getRentalId(), d.getReportedDate(), d.getDescription(), d.getSeverity(),
                    d.getRepairCost(), d.isChargedToCustomer(), d.isRepaired());
            d.setId(id);
        } else {
            executeUpdate("""
                            UPDATE damage_reports SET vehicle_id = ?, rental_id = ?, reported_date = ?, description = ?,
                                   severity = ?, repair_cost = ?, charged_to_customer = ?, repaired = ?
                            WHERE id = ?""",
                    d.getVehicleId(), d.getRentalId(), d.getReportedDate(), d.getDescription(), d.getSeverity(),
                    d.getRepairCost(), d.isChargedToCustomer(), d.isRepaired(), d.getId());
        }
        return d;
    }

    @Override
    public void deleteById(int id) {
        executeUpdate("DELETE FROM damage_reports WHERE id = ?", id);
    }

    @Override
    public long count() {
        return queryLong("SELECT COUNT(*) FROM damage_reports");
    }

    private DamageReport map(ResultSet rs) throws SQLException {
        DamageReport d = new DamageReport();
        d.setId(rs.getInt("id"));
        d.setVehicleId(rs.getInt("vehicle_id"));
        d.setRentalId(getNullableInt(rs, "rental_id"));
        d.setReportedDate(getDate(rs, "reported_date"));
        d.setDescription(rs.getString("description"));
        d.setSeverity(DamageSeverity.valueOf(rs.getString("severity")));
        d.setRepairCost(rs.getDouble("repair_cost"));
        d.setChargedToCustomer(rs.getInt("charged_to_customer") == 1);
        d.setRepaired(rs.getInt("repaired") == 1);
        d.setVehicleDisplayName(rs.getString("vehicle_name"));
        return d;
    }
}
