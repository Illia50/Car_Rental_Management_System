package org.example.car_rental_management_system.repositories.jdbc;

import org.example.car_rental_management_system.interfaces.ConnectionFactory;
import org.example.car_rental_management_system.models.vehicles.Car;
import org.example.car_rental_management_system.models.vehicles.ElectricCar;
import org.example.car_rental_management_system.models.vehicles.Motorcycle;
import org.example.car_rental_management_system.models.vehicles.Transmission;
import org.example.car_rental_management_system.models.vehicles.Van;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import org.example.car_rental_management_system.models.vehicles.VehicleType;
import org.example.car_rental_management_system.repositories.VehicleRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Maps the vehicle class hierarchy to the "vehicles" table plus one detail table per subclass
 * (class-table inheritance). Saving a vehicle always runs in a transaction.
 */
public class JdbcVehicleRepository extends JdbcRepositorySupport implements VehicleRepository {
    private static final String SELECT = """
            SELECT v.*, cd.seats, cd.transmission, ed.battery_capacity_kwh, ed.range_km,
                   vd.cargo_volume_m3, vd.max_load_kg, md.engine_cc
            FROM vehicles v
            LEFT JOIN car_details cd ON cd.vehicle_id = v.id
            LEFT JOIN electric_car_details ed ON ed.vehicle_id = v.id
            LEFT JOIN van_details vd ON vd.vehicle_id = v.id
            LEFT JOIN motorcycle_details md ON md.vehicle_id = v.id
            """;

    public JdbcVehicleRepository(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    @Override
    public Optional<Vehicle> findById(int id) {
        return queryOne(SELECT + " WHERE v.id = ?", this::map, id);
    }

    @Override
    public List<Vehicle> findAll() {
        return queryList(SELECT + " ORDER BY v.plate_number", this::map);
    }

    @Override
    public Optional<Vehicle> findByPlateNumber(String plateNumber) {
        return queryOne(SELECT + " WHERE v.plate_number = ?", this::map, plateNumber);
    }

    @Override
    public boolean existsByPlateNumber(String plateNumber, int excludeId) {
        return queryLong("SELECT COUNT(*) FROM vehicles WHERE plate_number = ? AND id <> ?", plateNumber, excludeId) > 0;
    }

    @Override
    public List<Vehicle> findByStatus(VehicleStatus status) {
        return queryList(SELECT + " WHERE v.status = ? ORDER BY v.plate_number", this::map, status);
    }

    @Override
    public List<Vehicle> search(String text, VehicleType type, VehicleStatus status) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (text != null && !text.isBlank()) {
            sql.append(" AND (lower(v.plate_number) LIKE ? OR lower(v.brand) LIKE ? OR lower(v.model) LIKE ?)");
            params.add(like(text));
            params.add(like(text));
            params.add(like(text));
        }
        if (type != null) {
            sql.append(" AND v.vehicle_type = ?");
            params.add(type);
        }
        if (status != null) {
            sql.append(" AND v.status = ?");
            params.add(status);
        }
        sql.append(" ORDER BY v.plate_number");
        return queryList(sql.toString(), this::map, params.toArray());
    }

    @Override
    public Vehicle save(Vehicle vehicle) {
        return connectionFactory.inTransaction(() -> {
            if (vehicle.getId() == 0) {
                int id = executeInsert("""
                                INSERT INTO vehicles (vehicle_type, plate_number, brand, model, production_year,
                                                      daily_rate, mileage, last_service_mileage, status)
                                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                        vehicle.getType(), vehicle.getPlateNumber(), vehicle.getBrand(), vehicle.getModel(),
                        vehicle.getProductionYear(), vehicle.getDailyRate(), vehicle.getMileage(),
                        vehicle.getLastServiceMileage(), vehicle.getStatus());
                vehicle.setId(id);
            } else {
                executeUpdate("""
                                UPDATE vehicles SET plate_number = ?, brand = ?, model = ?, production_year = ?,
                                       daily_rate = ?, mileage = ?, last_service_mileage = ?, status = ?
                                WHERE id = ?""",
                        vehicle.getPlateNumber(), vehicle.getBrand(), vehicle.getModel(), vehicle.getProductionYear(),
                        vehicle.getDailyRate(), vehicle.getMileage(), vehicle.getLastServiceMileage(),
                        vehicle.getStatus(), vehicle.getId());
            }
            saveDetails(vehicle);
            return vehicle;
        });
    }

    private void saveDetails(Vehicle vehicle) {
        if (vehicle instanceof Car car) {
            executeUpdate("""
                            INSERT INTO car_details (vehicle_id, seats, transmission) VALUES (?, ?, ?)
                            ON CONFLICT (vehicle_id) DO UPDATE SET seats = excluded.seats,
                                                                  transmission = excluded.transmission""",
                    car.getId(), car.getSeats(), car.getTransmission());
        }
        if (vehicle instanceof ElectricCar electric) {
            executeUpdate("""
                            INSERT INTO electric_car_details (vehicle_id, battery_capacity_kwh, range_km) VALUES (?, ?, ?)
                            ON CONFLICT (vehicle_id) DO UPDATE SET battery_capacity_kwh = excluded.battery_capacity_kwh,
                                                                  range_km = excluded.range_km""",
                    electric.getId(), electric.getBatteryCapacityKwh(), electric.getRangeKm());
        } else if (vehicle instanceof Van van) {
            executeUpdate("""
                            INSERT INTO van_details (vehicle_id, cargo_volume_m3, max_load_kg) VALUES (?, ?, ?)
                            ON CONFLICT (vehicle_id) DO UPDATE SET cargo_volume_m3 = excluded.cargo_volume_m3,
                                                                  max_load_kg = excluded.max_load_kg""",
                    van.getId(), van.getCargoVolumeM3(), van.getMaxLoadKg());
        } else if (vehicle instanceof Motorcycle motorcycle) {
            executeUpdate("""
                            INSERT INTO motorcycle_details (vehicle_id, engine_cc) VALUES (?, ?)
                            ON CONFLICT (vehicle_id) DO UPDATE SET engine_cc = excluded.engine_cc""",
                    motorcycle.getId(), motorcycle.getEngineCc());
        }
    }

    @Override
    public void updateStatus(int vehicleId, VehicleStatus status) {
        executeUpdate("UPDATE vehicles SET status = ? WHERE id = ?", status, vehicleId);
    }

    @Override
    public void deleteById(int id) {
        executeUpdate("DELETE FROM vehicles WHERE id = ?", id);
    }

    @Override
    public long count() {
        return queryLong("SELECT COUNT(*) FROM vehicles");
    }

    private Vehicle map(ResultSet rs) throws SQLException {
        Vehicle vehicle = VehicleType.valueOf(rs.getString("vehicle_type")).newInstance();
        vehicle.setId(rs.getInt("id"));
        vehicle.setPlateNumber(rs.getString("plate_number"));
        vehicle.setBrand(rs.getString("brand"));
        vehicle.setModel(rs.getString("model"));
        vehicle.setProductionYear(rs.getInt("production_year"));
        vehicle.setDailyRate(rs.getDouble("daily_rate"));
        vehicle.setMileage(rs.getInt("mileage"));
        vehicle.setLastServiceMileage(rs.getInt("last_service_mileage"));
        vehicle.setStatus(VehicleStatus.valueOf(rs.getString("status")));
        if (vehicle instanceof Car car && rs.getString("transmission") != null) {
            car.setSeats(rs.getInt("seats"));
            car.setTransmission(Transmission.valueOf(rs.getString("transmission")));
        }
        if (vehicle instanceof ElectricCar electric && getNullableDouble(rs, "battery_capacity_kwh") != null) {
            electric.setBatteryCapacityKwh(rs.getDouble("battery_capacity_kwh"));
            electric.setRangeKm(rs.getInt("range_km"));
        } else if (vehicle instanceof Van van && getNullableDouble(rs, "cargo_volume_m3") != null) {
            van.setCargoVolumeM3(rs.getDouble("cargo_volume_m3"));
            van.setMaxLoadKg(rs.getInt("max_load_kg"));
        } else if (vehicle instanceof Motorcycle motorcycle && getNullableInt(rs, "engine_cc") != null) {
            motorcycle.setEngineCc(rs.getInt("engine_cc"));
        }
        return vehicle;
    }
}
