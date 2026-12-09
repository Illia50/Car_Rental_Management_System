package org.example.car_rental_management_system.repositories.jdbc;

import org.example.car_rental_management_system.interfaces.ConnectionFactory;
import org.example.car_rental_management_system.models.users.CustomerAccount;
import org.example.car_rental_management_system.models.users.Role;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.repositories.UserRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JdbcUserRepository extends JdbcRepositorySupport implements UserRepository {

    public JdbcUserRepository(ConnectionFactory connectionFactory) {
        super(connectionFactory);
    }

    @Override
    public Optional<User> findById(int id) {
        return queryOne("SELECT * FROM users WHERE id = ?", this::map, id);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return queryOne("SELECT * FROM users WHERE lower(username) = lower(?)", this::map, username);
    }

    @Override
    public Optional<User> findByCustomerId(int customerId) {
        return queryOne("SELECT * FROM users WHERE customer_id = ?", this::map, customerId);
    }

    @Override
    public boolean existsByUsername(String username, int excludeId) {
        return queryLong("SELECT COUNT(*) FROM users WHERE lower(username) = lower(?) AND id <> ?",
                username, excludeId) > 0;
    }

    @Override
    public List<User> findAll() {
        return queryList("SELECT * FROM users ORDER BY CASE role WHEN 'ADMIN' THEN 0 WHEN 'MANAGER' THEN 1 WHEN 'MECHANIC' THEN 2 ELSE 3 END, full_name", this::map);
    }

    @Override
    public User save(User u) {
        if (u.getId() == 0) {
            int id = executeInsert("""
                            INSERT INTO users (username, password_hash, password_salt, full_name, role, active, customer_id)
                            VALUES (?, ?, ?, ?, ?, ?, ?)""",
                    u.getUsername(), u.getPasswordHash(), u.getPasswordSalt(), u.getFullName(), u.getRole(),
                    u.isActive(), customerId(u));
            u.setId(id);
        } else {
            executeUpdate("""
                            UPDATE users SET username = ?, password_hash = ?, password_salt = ?, full_name = ?,
                                   role = ?, active = ?, customer_id = ?
                            WHERE id = ?""",
                    u.getUsername(), u.getPasswordHash(), u.getPasswordSalt(), u.getFullName(), u.getRole(),
                    u.isActive(), customerId(u), u.getId());
        }
        return u;
    }

    @Override
    public void deleteById(int id) {
        executeUpdate("DELETE FROM users WHERE id = ?", id);
    }

    @Override
    public long count() {
        return queryLong("SELECT COUNT(*) FROM users");
    }

    private User map(ResultSet rs) throws SQLException {
        User u = User.forRole(Role.valueOf(rs.getString("role")));
        u.setId(rs.getInt("id"));
        u.setUsername(rs.getString("username"));
        u.setFullName(rs.getString("full_name"));
        u.setPasswordCredentials(rs.getString("password_hash"), rs.getString("password_salt"));
        u.setActive(rs.getInt("active") == 1);
        if (u instanceof CustomerAccount account) {
            account.setCustomerId(getNullableInt(rs, "customer_id"));
        }
        return u;
    }

    private static Integer customerId(User u) {
        return u instanceof CustomerAccount account ? account.getCustomerId() : null;
    }
}
