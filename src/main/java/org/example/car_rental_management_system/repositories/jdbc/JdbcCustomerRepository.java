package org.example.car_rental_management_system.repositories.jdbc;

import org.example.car_rental_management_system.interfaces.ConnectionFactory;
import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.repositories.CustomerRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcCustomerRepository extends JdbcRepositorySupport implements CustomerRepository {

    public JdbcCustomerRepository(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    @Override
    public Optional<Customer> findById(int id) {
        return queryOne("SELECT * FROM customers WHERE id = ?", this::map, id);
    }

    @Override
    public List<Customer> findAll() {
        return queryList("SELECT * FROM customers ORDER BY last_name, first_name", this::map);
    }

    @Override
    public List<Customer> search(String text, Boolean licenseValid, LocalDate today) {
        StringBuilder sql = new StringBuilder("SELECT * FROM customers WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (text != null && !text.isBlank()) {
            sql.append(" AND (lower(first_name || ' ' || last_name) LIKE ? OR lower(email) LIKE ?"
                    + " OR phone LIKE ? OR lower(license_number) LIKE ?)");
            for (int i = 0; i < 4; i++) {
                params.add(like(text));
            }
        }
        if (licenseValid != null) {
            sql.append(licenseValid ? " AND license_expiry >= ?" : " AND license_expiry < ?");
            params.add(today);
        }
        sql.append(" ORDER BY last_name, first_name");
        return queryList(sql.toString(), this::map, params.toArray());
    }

    @Override
    public boolean existsByEmail(String email, int excludeId) {
        return queryLong("SELECT COUNT(*) FROM customers WHERE lower(email) = lower(?) AND id <> ?", email, excludeId) > 0;
    }

    @Override
    public boolean existsByLicenseNumber(String licenseNumber, int excludeId) {
        return queryLong("SELECT COUNT(*) FROM customers WHERE license_number = ? AND id <> ?",
                licenseNumber, excludeId) > 0;
    }

    @Override
    public Customer save(Customer c) {
        if (c.getId() == 0) {
            int id = executeInsert("""
                            INSERT INTO customers (first_name, last_name, email, phone, date_of_birth,
                                                   license_number, license_expiry)
                            VALUES (?, ?, ?, ?, ?, ?, ?)""",
                    c.getFirstName(), c.getLastName(), c.getEmail(), c.getPhone(), c.getDateOfBirth(),
                    c.getLicenseNumber(), c.getLicenseExpiry());
            c.setId(id);
        } else {
            executeUpdate("""
                            UPDATE customers SET first_name = ?, last_name = ?, email = ?, phone = ?,
                                   date_of_birth = ?, license_number = ?, license_expiry = ?
                            WHERE id = ?""",
                    c.getFirstName(), c.getLastName(), c.getEmail(), c.getPhone(), c.getDateOfBirth(),
                    c.getLicenseNumber(), c.getLicenseExpiry(), c.getId());
        }
        return c;
    }

    @Override
    public void deleteById(int id) {
        executeUpdate("DELETE FROM customers WHERE id = ?", id);
    }

    @Override
    public long count() {
        return queryLong("SELECT COUNT(*) FROM customers");
    }

    private Customer map(ResultSet rs) throws SQLException {
        Customer c = new Customer();
        c.setId(rs.getInt("id"));
        c.setFirstName(rs.getString("first_name"));
        c.setLastName(rs.getString("last_name"));
        c.setEmail(rs.getString("email"));
        c.setPhone(rs.getString("phone"));
        c.setDateOfBirth(getDate(rs, "date_of_birth"));
        c.setLicenseNumber(rs.getString("license_number"));
        c.setLicenseExpiry(getDate(rs, "license_expiry"));
        return c;
    }
}
