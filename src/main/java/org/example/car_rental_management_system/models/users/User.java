package org.example.car_rental_management_system.models.users;

import org.example.car_rental_management_system.util.Validator;

import java.util.regex.Pattern;

/**
 * System user. Each subclass decides which parts of the system it may use,
 * so the user interface asks the object ("canManageFleet()") instead of checking role names.
 */
public abstract class User {
    private static final Pattern USERNAME = Pattern.compile("^[a-zA-Z0-9_.]{2,30}$");

    private int id;
    private String username;
    private String fullName;
    private String passwordHash;
    private String passwordSalt;
    private boolean active = true;

    /** Factory method that returns the subclass matching a stored role. */
    public static User forRole(Role role) {
        return switch (Validator.requireNonNull(role, "Role")) {
            case ADMIN -> new Administrator();
            case MANAGER -> new Manager();
            case MECHANIC -> new Mechanic();
            case CUSTOMER -> new CustomerAccount();
        };
    }

    public abstract Role getRole();

    public abstract boolean canManageFleet();

    public abstract boolean canManageCustomers();

    public abstract boolean canManageRentals();

    public abstract boolean canManageMaintenance();

    public abstract boolean canManageDamages();

    public abstract boolean canViewReports();

    public boolean canManageUsers() {
        return false;
    }

    /** Only customer accounts see the "My rentals" screen. */
    public boolean canViewOwnRentals() {
        return false;
    }

    /** Short text shown after login: what this role may do (same call, different answer per role). */
    public abstract String describeAccess();

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = Validator.requirePattern(username, USERNAME, "Username",
                "Use 2-30 letters, digits, '_' or '.'.");
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = Validator.requireText(fullName, "Full name", 60);
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getPasswordSalt() {
        return passwordSalt;
    }

    public void setPasswordCredentials(String passwordHash, String passwordSalt) {
        this.passwordHash = Validator.requireText(passwordHash, "Password hash", 200);
        this.passwordSalt = Validator.requireText(passwordSalt, "Password salt", 200);
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return fullName + " (" + getRole().getLabel() + ")";
    }
}
