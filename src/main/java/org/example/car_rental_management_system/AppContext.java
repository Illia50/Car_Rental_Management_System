package org.example.car_rental_management_system;

import org.example.car_rental_management_system.database.DatabaseInitializer;
import org.example.car_rental_management_system.database.SqliteConnectionFactory;
import org.example.car_rental_management_system.interfaces.ConnectionFactory;
import org.example.car_rental_management_system.repositories.CustomerRepository;
import org.example.car_rental_management_system.repositories.DamageRepository;
import org.example.car_rental_management_system.repositories.MaintenanceRepository;
import org.example.car_rental_management_system.repositories.RentalRepository;
import org.example.car_rental_management_system.repositories.ReportRepository;
import org.example.car_rental_management_system.repositories.UserRepository;
import org.example.car_rental_management_system.repositories.VehicleRepository;
import org.example.car_rental_management_system.repositories.jdbc.JdbcCustomerRepository;
import org.example.car_rental_management_system.repositories.jdbc.JdbcDamageRepository;
import org.example.car_rental_management_system.repositories.jdbc.JdbcMaintenanceRepository;
import org.example.car_rental_management_system.repositories.jdbc.JdbcRentalRepository;
import org.example.car_rental_management_system.repositories.jdbc.JdbcReportRepository;
import org.example.car_rental_management_system.repositories.jdbc.JdbcUserRepository;
import org.example.car_rental_management_system.repositories.jdbc.JdbcVehicleRepository;
import org.example.car_rental_management_system.services.AuthService;
import org.example.car_rental_management_system.services.CustomerService;
import org.example.car_rental_management_system.services.DamageService;
import org.example.car_rental_management_system.services.EventPublisher;
import org.example.car_rental_management_system.services.LoggingEventListener;
import org.example.car_rental_management_system.services.MaintenanceService;
import org.example.car_rental_management_system.services.PricingService;
import org.example.car_rental_management_system.services.RentalService;
import org.example.car_rental_management_system.services.ReportService;
import org.example.car_rental_management_system.services.UserService;
import org.example.car_rental_management_system.services.VehicleService;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;

/**
 * Composition root: the only place where concrete classes are created and connected.
 * Services receive repository interfaces through their constructors (dependency injection by hand).
 */
public class AppContext {
    public static final String DB_PATH_PROPERTY = "carrental.db";
    public static final String DEFAULT_DB_PATH = "data/car_rental.db";

    private final ConnectionFactory connectionFactory;
    private final EventPublisher events = new EventPublisher();

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final RentalRepository rentalRepository;
    private final MaintenanceRepository maintenanceRepository;
    private final DamageRepository damageRepository;

    private final AuthService authService;
    private final UserService userService;
    private final VehicleService vehicleService;
    private final CustomerService customerService;
    private final PricingService pricingService;
    private final RentalService rentalService;
    private final MaintenanceService maintenanceService;
    private final DamageService damageService;
    private final ReportService reportService;

    public AppContext(String jdbcUrl, Clock clock) {
        connectionFactory = new SqliteConnectionFactory(jdbcUrl);
        userRepository = new JdbcUserRepository(connectionFactory);
        customerRepository = new JdbcCustomerRepository(connectionFactory);
        vehicleRepository = new JdbcVehicleRepository(connectionFactory);
        rentalRepository = new JdbcRentalRepository(connectionFactory);
        maintenanceRepository = new JdbcMaintenanceRepository(connectionFactory);
        damageRepository = new JdbcDamageRepository(connectionFactory);
        ReportRepository reportRepository = new JdbcReportRepository(connectionFactory);

        pricingService = new PricingService();
        authService = new AuthService(userRepository);
        userService = new UserService(userRepository, rentalRepository);
        vehicleService = new VehicleService(vehicleRepository, rentalRepository);
        customerService = new CustomerService(connectionFactory, customerRepository, rentalRepository, userService,
                clock);
        rentalService = new RentalService(connectionFactory, rentalRepository, vehicleRepository, customerRepository,
                damageRepository, pricingService, events, clock);
        maintenanceService = new MaintenanceService(connectionFactory, maintenanceRepository, vehicleRepository,
                damageRepository, clock);
        damageService = new DamageService(connectionFactory, damageRepository, vehicleRepository, rentalRepository,
                maintenanceRepository);
        reportService = new ReportService(reportRepository);

        events.subscribe(new LoggingEventListener());
    }

    /** Context for the desktop application: file database in ./data (overridable with -Dcarrental.db=path). */
    public static AppContext createDefault() {
        Path dbFile = Path.of(System.getProperty(DB_PATH_PROPERTY, DEFAULT_DB_PATH)).toAbsolutePath();
        try {
            Files.createDirectories(dbFile.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create database folder " + dbFile.getParent(), e);
        }
        return new AppContext("jdbc:sqlite:" + dbFile, Clock.systemDefaultZone());
    }

    /** Creates tables and, for an empty database, demo data. */
    public void initializeDatabase(boolean seedDemoData) {
        new DatabaseInitializer(connectionFactory).createSchema();
        if (seedDemoData) {
            new DataSeeder(this).seedIfEmpty();
        }
    }

    public ConnectionFactory getConnectionFactory() {
        return connectionFactory;
    }

    public EventPublisher getEvents() {
        return events;
    }

    public UserRepository getUserRepository() {
        return userRepository;
    }

    public CustomerRepository getCustomerRepository() {
        return customerRepository;
    }

    public VehicleRepository getVehicleRepository() {
        return vehicleRepository;
    }

    public RentalRepository getRentalRepository() {
        return rentalRepository;
    }

    public MaintenanceRepository getMaintenanceRepository() {
        return maintenanceRepository;
    }

    public DamageRepository getDamageRepository() {
        return damageRepository;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public UserService getUserService() {
        return userService;
    }

    public VehicleService getVehicleService() {
        return vehicleService;
    }

    public CustomerService getCustomerService() {
        return customerService;
    }

    public PricingService getPricingService() {
        return pricingService;
    }

    public RentalService getRentalService() {
        return rentalService;
    }

    public MaintenanceService getMaintenanceService() {
        return maintenanceService;
    }

    public DamageService getDamageService() {
        return damageService;
    }

    public ReportService getReportService() {
        return reportService;
    }
}
