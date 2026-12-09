package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.exceptions.AuthenticationException;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.repositories.UserRepository;
import org.example.car_rental_management_system.util.PasswordHasher;

import java.util.logging.Logger;

/** Checks login credentials. The same message is used for unknown users and wrong passwords. */
public class AuthService {
    private static final Logger LOG = Logger.getLogger(AuthService.class.getName());
    private static final String WRONG_CREDENTIALS = "Wrong username or password.";

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new AuthenticationException("Enter both username and password.");
        }
        User user = userRepository.findByUsername(username.trim())
                .orElseThrow(() -> new AuthenticationException(WRONG_CREDENTIALS));
        if (!PasswordHasher.matches(password, user.getPasswordSalt(), user.getPasswordHash())) {
            LOG.warning("Failed login for user '" + username + "'");
            throw new AuthenticationException(WRONG_CREDENTIALS);
        }
        if (!user.isActive()) {
            throw new AuthenticationException("This account is deactivated. Contact the administrator.");
        }
        LOG.info("User '" + user.getUsername() + "' logged in as " + user.getRole());
        return user;
    }
}
