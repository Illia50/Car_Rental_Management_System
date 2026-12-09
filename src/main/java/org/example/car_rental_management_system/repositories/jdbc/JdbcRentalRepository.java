package org.example.car_rental_management_system.repositories.jdbc;

import org.example.car_rental_management_system.interfaces.ConnectionFactory;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.RentalFilter;
import org.example.car_rental_management_system.models.rentals.RentalStatus;
import org.example.car_rental_management_system.repositories.RentalRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcRentalRepository extends JdbcRepositorySupport implements RentalRepository {
    private static final String SELECT = """
            SELECT r.*, c.first_name || ' ' || c.last_name AS customer_name,
                   v.brand || ' ' || v.model || ' (' || v.plate_number || ')' AS vehicle_name
            FROM rentals r
            JOIN customers c ON c.id = r.customer_id
            JOIN vehicles v ON v.id = r.vehicle_id
            """;
    private static final String ORDER = " ORDER BY r.start_date DESC, r.id DESC";

    public JdbcRentalRepository(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    @Override
    public Optional<Rental> findById(int id) {
        return queryOne(SELECT + " WHERE r.id = ?", this::map, id);
    }

    @Override
    public List<Rental> findAll() {
        return queryList(SELECT + ORDER, this::map);
    }

    @Override
    public List<Rental> search(RentalFilter filter) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (filter.text() != null && !filter.text().isBlank()) {
            sql.append(" AND (lower(c.first_name || ' ' || c.last_name) LIKE ? OR lower(v.plate_number) LIKE ?"
                    + " OR lower(v.brand || ' ' || v.model) LIKE ?)");
            params.add(like(filter.text()));
            params.add(like(filter.text()));
            params.add(like(filter.text()));
        }
        if (filter.status() != null) {
            sql.append(" AND r.status = ?");
            params.add(filter.status());
        }
        if (filter.from() != null) {
            sql.append(" AND r.start_date >= ?");
            params.add(filter.from());
        }
        if (filter.to() != null) {
            sql.append(" AND r.start_date <= ?");
            params.add(filter.to());
        }
        if (filter.overdueOnly()) {
            sql.append(" AND r.status = 'ACTIVE' AND r.planned_end_date < ?");
            params.add(filter.today());
        }
        sql.append(ORDER);
        return queryList(sql.toString(), this::map, params.toArray());
    }

    @Override
    public boolean existsOverlapping(int vehicleId, LocalDate start, LocalDate end, int excludeRentalId) {
        return queryLong("""
                        SELECT COUNT(*) FROM rentals
                        WHERE vehicle_id = ? AND status IN ('RESERVED', 'ACTIVE')
                          AND start_date < ? AND planned_end_date > ? AND id <> ?""",
                vehicleId, end, start, excludeRentalId) > 0;
    }

    @Override
    public long countByVehicle(int vehicleId) {
        return queryLong("SELECT COUNT(*) FROM rentals WHERE vehicle_id = ?", vehicleId);
    }

    @Override
    public long countByCustomer(int customerId) {
        return queryLong("SELECT COUNT(*) FROM rentals WHERE customer_id = ?", customerId);
    }

    @Override
    public long countOpenByCustomer(int customerId) {
        return queryLong("SELECT COUNT(*) FROM rentals WHERE customer_id = ? AND status IN ('RESERVED', 'ACTIVE')",
                customerId);
    }

    @Override
    public long countByUser(int userId) {
        return queryLong("SELECT COUNT(*) FROM rentals WHERE created_by = ?", userId);
    }

    @Override
    public List<Rental> findByVehicle(int vehicleId) {
        return queryList(SELECT + " WHERE r.vehicle_id = ?" + ORDER, this::map, vehicleId);
    }

    @Override
    public List<Rental> findByCustomer(int customerId) {
        return queryList(SELECT + " WHERE r.customer_id = ?" + ORDER, this::map, customerId);
    }

    @Override
    public Rental save(Rental r) {
        if (r.getId() == 0) {
            int id = executeInsert("""
                            INSERT INTO rentals (customer_id, vehicle_id, created_by, start_date, planned_end_date,
                                                 actual_return_date, start_mileage, end_mileage, daily_rate,
                                                 with_insurance, deposit, planned_price, extra_charges,
                                                 final_price, status)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                    r.getCustomerId(), r.getVehicleId(), r.getCreatedByUserId(), r.getStartDate(),
                    r.getPlannedEndDate(), r.getActualReturnDate(), r.getStartMileage(), r.getEndMileage(),
                    r.getDailyRate(), r.isWithInsurance(), r.getDeposit(), r.getPlannedPrice(), r.getExtraCharges(),
                    r.getFinalPrice(), r.getStatus());
            r.setId(id);
        } else {
            executeUpdate("""
                            UPDATE rentals SET customer_id = ?, vehicle_id = ?, start_date = ?, planned_end_date = ?,
                                   actual_return_date = ?, start_mileage = ?, end_mileage = ?, daily_rate = ?,
                                   with_insurance = ?, deposit = ?, planned_price = ?, extra_charges = ?,
                                   final_price = ?, status = ?
                            WHERE id = ?""",
                    r.getCustomerId(), r.getVehicleId(), r.getStartDate(), r.getPlannedEndDate(),
                    r.getActualReturnDate(), r.getStartMileage(), r.getEndMileage(), r.getDailyRate(),
                    r.isWithInsurance(), r.getDeposit(), r.getPlannedPrice(), r.getExtraCharges(),
                    r.getFinalPrice(), r.getStatus(), r.getId());
        }
        return r;
    }

    @Override
    public void deleteById(int id) {
        executeUpdate("DELETE FROM rentals WHERE id = ?", id);
    }

    @Override
    public long count() {
        return queryLong("SELECT COUNT(*) FROM rentals");
    }

    private Rental map(ResultSet rs) throws SQLException {
        Rental r = new Rental();
        r.setId(rs.getInt("id"));
        r.setCustomerId(rs.getInt("customer_id"));
        r.setVehicleId(rs.getInt("vehicle_id"));
        r.setCreatedByUserId(rs.getInt("created_by"));
        r.setPeriod(getDate(rs, "start_date"), getDate(rs, "planned_end_date"));
        r.setActualReturnDate(getDate(rs, "actual_return_date"));
        r.setStartMileage(rs.getInt("start_mileage"));
        r.setEndMileage(getNullableInt(rs, "end_mileage"));
        r.setDailyRate(rs.getDouble("daily_rate"));
        r.setWithInsurance(rs.getInt("with_insurance") == 1);
        r.setDeposit(rs.getDouble("deposit"));
        r.setPlannedPrice(rs.getDouble("planned_price"));
        r.setExtraCharges(rs.getDouble("extra_charges"));
        r.setFinalPrice(getNullableDouble(rs, "final_price"));
        r.setStatus(RentalStatus.valueOf(rs.getString("status")));
        r.setCustomerName(rs.getString("customer_name"));
        r.setVehicleDisplayName(rs.getString("vehicle_name"));
        return r;
    }
}
