package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.exceptions.BusinessRuleException;
import org.example.car_rental_management_system.interfaces.ConnectionFactory;
import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.models.users.Role;
import org.example.car_rental_management_system.repositories.CustomerRepository;
import org.example.car_rental_management_system.repositories.RentalRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Customer management with uniqueness rules for e-mail and licence number.
 * Registering a customer also creates their login (first name / last name) in the same transaction.
 */
public class CustomerService {
    private final ConnectionFactory transactions;
    private final CustomerRepository customerRepository;
    private final RentalRepository rentalRepository;
    private final UserService userService;
    private final Clock clock;

    public CustomerService(ConnectionFactory transactions, CustomerRepository customerRepository,
                           RentalRepository rentalRepository, UserService userService, Clock clock) {
        this.transactions = transactions;
        this.customerRepository = customerRepository;
        this.rentalRepository = rentalRepository;
        this.userService = userService;
        this.clock = clock;
    }

    public Optional<Customer> findById(int id) {
        return customerRepository.findById(id);
    }

    public List<Customer> findAll() {
        return customerRepository.findAll();
    }

    public List<Customer> search(String text, Boolean licenseValid) {
        return customerRepository.search(text, licenseValid, LocalDate.now(clock));
    }

    public Customer save(Customer customer) {
        if (customerRepository.existsByEmail(customer.getEmail(), customer.getId())) {
            throw new BusinessRuleException("A customer with e-mail " + customer.getEmail() + " already exists.");
        }
        if (customerRepository.existsByLicenseNumber(customer.getLicenseNumber(), customer.getId())) {
            throw new BusinessRuleException("A customer with licence number " + customer.getLicenseNumber()
                    + " already exists.");
        }
        return transactions.inTransaction(() -> {
            boolean isNew = customer.getId() == 0;
            Customer saved = customerRepository.save(customer);
            if (isNew) {
                userService.createCustomerAccount(saved);
            } else {
                userService.findByCustomer(saved.getId()).ifPresent(account -> userService.updateUser(account.getId(),
                        saved.getFirstName(), saved.getLastName(), Role.CUSTOMER, account.isActive()));
            }
            return saved;
        });
    }

    public void delete(int customerId) {
        if (rentalRepository.countByCustomer(customerId) > 0) {
            throw new BusinessRuleException("This customer has rentals and cannot be deleted.");
        }
        customerRepository.deleteById(customerId); // the login is removed by ON DELETE CASCADE
    }
}
