package org.example.car_rental_management_system.repositories.jdbc;

import org.example.car_rental_management_system.interfaces.ConnectionFactory;
import org.example.car_rental_management_system.models.reports.FleetReportRow;
import org.example.car_rental_management_system.models.reports.RevenueReportRow;
import org.example.car_rental_management_system.models.vehicles.VehicleType;
import org.example.car_rental_management_system.repositories.ReportRepository;

import java.time.LocalDate;
import java.util.List;

public class JdbcReportRepository extends JdbcRepositorySupport implements ReportRepository {

    public JdbcReportRepository(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    @Override
    public List<RevenueReportRow> revenueByVehicleType(LocalDate from, LocalDate to) {
        return queryList("""
                        SELECT v.vehicle_type,
                               COUNT(r.id) AS rentals,
                               COALESCE(SUM(julianday(r.actual_return_date) - julianday(r.start_date)), 0) AS days,
                               COALESCE(SUM(r.planned_price), 0) AS rental_revenue,
                               COALESCE(SUM(r.extra_charges), 0) AS extras,
                               COALESCE(SUM(r.final_price), 0) AS total
                        FROM rentals r
                        JOIN vehicles v ON v.id = r.vehicle_id
                        WHERE r.status = 'COMPLETED' AND r.actual_return_date BETWEEN ? AND ?
                        GROUP BY v.vehicle_type
                        ORDER BY total DESC""",
                rs -> new RevenueReportRow(
                        VehicleType.valueOf(rs.getString("vehicle_type")).getLabel(),
                        rs.getInt("rentals"),
                        Math.round(rs.getDouble("days")),
                        rs.getDouble("rental_revenue"),
                        rs.getDouble("extras"),
                        rs.getDouble("total")),
                from, to);
    }

    @Override
    public List<FleetReportRow> fleetPerformance(LocalDate from, LocalDate to) {
        String completedInPeriod = "r.vehicle_id = v.id AND r.status = 'COMPLETED' AND r.actual_return_date BETWEEN ? AND ?";
        String sql = """
                SELECT * FROM (
                    SELECT v.plate_number, v.brand || ' ' || v.model AS vehicle, v.vehicle_type,
                           (SELECT COUNT(*) FROM rentals r WHERE %1$s) AS rentals,
                           (SELECT COALESCE(SUM(julianday(r.actual_return_date) - julianday(r.start_date)), 0)
                              FROM rentals r WHERE %1$s) AS days,
                           (SELECT COALESCE(SUM(r.final_price), 0) FROM rentals r WHERE %1$s) AS revenue,
                           (SELECT COALESCE(SUM(m.cost), 0) FROM maintenance_records m
                              WHERE m.vehicle_id = v.id AND m.completed_date BETWEEN ? AND ?) AS maintenance,
                           (SELECT COALESCE(SUM(d.repair_cost), 0) FROM damage_reports d
                              WHERE d.vehicle_id = v.id AND d.charged_to_customer = 0
                                AND d.reported_date BETWEEN ? AND ?) AS damage
                    FROM vehicles v
                ) ORDER BY (revenue - maintenance - damage) DESC, plate_number""".formatted(completedInPeriod);
        return queryList(sql,
                rs -> {
                    double revenue = rs.getDouble("revenue");
                    double maintenance = rs.getDouble("maintenance");
                    double damage = rs.getDouble("damage");
                    return new FleetReportRow(
                            rs.getString("plate_number"),
                            rs.getString("vehicle"),
                            VehicleType.valueOf(rs.getString("vehicle_type")).getLabel(),
                            rs.getInt("rentals"),
                            Math.round(rs.getDouble("days")),
                            revenue, maintenance, damage,
                            Math.round((revenue - maintenance - damage) * 100.0) / 100.0);
                },
                from, to, from, to, from, to, from, to, from, to);
    }
}
