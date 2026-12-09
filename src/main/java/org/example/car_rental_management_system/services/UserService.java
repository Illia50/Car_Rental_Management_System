package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.exceptions.BusinessRuleException;
import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.models.users.CustomerAccount;
import org.example.car_rental_management_system.models.users.Role;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.repositories.RentalRepository;
import org.example.car_rental_management_system.repositories.UserRepository;
import org.example.car_rental_management_system.util.LoginGenerator;
import org.example.car_rental_management_system.util.PasswordHasher;
import org.example.car_rental_management_system.util.Validator;

import java.util.List;
import java.util.Optional;

/**
 * User accounts. Login data is never typed in by hand: the login is the first name and the password
 * is the last name (see {@link LoginGenerator}). Only the password hash and salt are stored.
 */
public class UserService {
    private final UserRepository userRepository;
    private final RentalRepository rentalRepository;

    public UserService(UserRepository userRepository, RentalRepository rentalRepository) {
        this.userRepository = userRepository;
        this.rentalRepository = rentalRepository;
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    public List<User> findActiveByRole(Role role) {
        return userRepository.findAll().stream().filter(u -> u.isActive() && u.getRole() == role).toList();
    }

    public Optional<User> findByCustomer(int customerId) {
        return userRepository.findByCustomerId(customerId);
    }

    /** Registers an administrator, a manager or a mechanic. Login = first name, password = last name. */
    public User createStaff(String firstName, String lastName, Role role) {
        if (Validator.requireNonNull(role, "Role") == Role.CUSTOMER) {
            throw new ValidationException("Customer accounts are created together with the customer.");
        }
        return createAccount(firstName, lastName, role, null);
    }

    /** Creates the login of a newly registered customer. Login = first name, password = last name. */
    public User createCustomerAccount(Customer customer) {
        return createAccount(customer.getFirstName(), customer.getLastName(), Role.CUSTOMER, customer.getId());
    }

    /**
     * Changes the name, role or active flag of an existing account. The login and the password stay the same,
     * so the person can keep using them. The role of a customer account cannot be changed.
     */
    public User updateUser(int id, String firstName, String lastName, Role role, boolean active) {
        User existing = userRepository.findById(id).orElseThrow(() -> new BusinessRuleException("User no longer exists."));
        Validator.requireNonNull(role, "Role");
        if ((existing.getRole() == Role.CUSTOMER) != (role == Role.CUSTOMER)) {
            throw new BusinessRuleException("A customer account cannot become a staff account or the other way round.");
        }
        if (existing.getRole() == Role.ADMIN && (role != Role.ADMIN || !active)) {
            ensureAnotherActiveAdmin(id);
        }
        User user = User.forRole(role);
        user.setId(id);
        user.setUsername(existing.getUsername());
        user.setFullName(fullName(firstName, lastName));
        user.setActive(active);
        user.setPasswordCredentials(existing.getPasswordHash(), existing.getPasswordSalt());
        if (user instanceof CustomerAccount account && existing instanceof CustomerAccount old) {
            account.setCustomerId(old.getCustomerId());
        }
        return userRepository.save(user);
    }

    /** Sets the password back to the last name, e.g. when a person has forgotten it. */
    public void resetPassword(int id, String lastName) {
        User user = userRepository.findById(id).orElseThrow(() -> new BusinessRuleException("User no longer exists."));
        setPassword(user, LoginGenerator.password(lastName));
        userRepository.save(user);
    }

    public void deleteUser(int id, User currentUser) {
        if (id == currentUser.getId()) {
            throw new BusinessRuleException("You cannot delete your own account.");
        }
        User user = userRepository.findById(id).orElseThrow(() -> new BusinessRuleException("User no longer exists."));
        if (user.getRole() == Role.CUSTOMER) {
            throw new BusinessRuleException("A customer account is deleted together with the customer "
                    + "(Customers tab). You can deactivate it instead.");
        }
        if (user.getRole() == Role.ADMIN) {
            ensureAnotherActiveAdmin(id);
        }
        if (rentalRepository.countByUser(id) > 0) {
            throw new BusinessRuleException("This user has created rentals and cannot be deleted. "
                    + "Deactivate the account instead.");
        }
        userRepository.deleteById(id);
    }

    private User createAccount(String firstName, String lastName, Role role, Integer customerId) {
        String password = LoginGenerator.password(lastName);
        User user = User.forRole(role);
        user.setFullName(fullName(firstName, lastName));
        user.setUsername(LoginGenerator.username(firstName, name -> userRepository.existsByUsername(name, 0)));
        user.setActive(true);
        if (user instanceof CustomerAccount account) {
            account.setCustomerId(Validator.requireNonNull(customerId, "Customer"));
        }
        setPassword(user, password);
        return userRepository.save(user);
    }

    private static String fullName(String firstName, String lastName) {
        return Validator.requireText(firstName, "First name", 40) + " " + Validator.requireText(lastName, "Last name", 40);
    }

    private void ensureAnotherActiveAdmin(int excludedId) {
        boolean otherAdmin = userRepository.findAll().stream()
                .anyMatch(u -> u.getId() != excludedId && u.isActive() && u.getRole() == Role.ADMIN);
        if (!otherAdmin) {
            throw new BusinessRuleException("The system must keep at least one active administrator.");
        }
    }

    private static void setPassword(User user, String password) {
        String salt = PasswordHasher.generateSalt();
        user.setPasswordCredentials(PasswordHasher.hash(password, salt), salt);
    }
}
