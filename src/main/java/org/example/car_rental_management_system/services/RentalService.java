package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.exceptions.BusinessRuleException;
import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.interfaces.Chargeable;
import org.example.car_rental_management_system.interfaces.ConnectionFactory;
import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.models.damages.DamageReport;
import org.example.car_rental_management_system.models.payment.PriceQuote;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.RentalFilter;
import org.example.car_rental_management_system.models.rentals.RentalStatus;
import org.example.car_rental_management_system.models.rentals.ReturnSummary;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import org.example.car_rental_management_system.repositories.CustomerRepository;
import org.example.car_rental_management_system.repositories.DamageRepository;
import org.example.car_rental_management_system.repositories.RentalRepository;
import org.example.car_rental_management_system.repositories.VehicleRepository;
import org.example.car_rental_management_system.util.Money;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Core business process of the system: reserving, picking up, returning and cancelling rentals.
 * Every operation that changes more than one table runs in a single transaction.
 */
public class RentalService {
    public static final int MAX_OPEN_RENTALS_PER_CUSTOMER = 3;
    public static final int MAX_RENTAL_DAYS = 90;

    private final ConnectionFactory transactions;
    private final RentalRepository rentalRepository;
    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;
    private final DamageRepository damageRepository;
    private final PricingService pricingService;
    private final EventPublisher events;
    private final Clock clock;

    public RentalService(ConnectionFactory transactions, RentalRepository rentalRepository,
                         VehicleRepository vehicleRepository, CustomerRepository customerRepository,
                         DamageRepository damageRepository, PricingService pricingService,
                         EventPublisher events, Clock clock) {
        this.transactions = transactions;
        this.rentalRepository = rentalRepository;
        this.vehicleRepository = vehicleRepository;
        this.customerRepository = customerRepository;
        this.damageRepository = damageRepository;
        this.pricingService = pricingService;
        this.events = events;
        this.clock = clock;
    }

    public List<Rental> search(RentalFilter filter) {
        return rentalRepository.search(filter);
    }

    public List<Rental> findOverdue() {
        return rentalRepository.search(new RentalFilter(null, null, null, null, true, today()));
    }

    public List<Rental> findByVehicle(int vehicleId) {
        return rentalRepository.findByVehicle(vehicleId);
    }

    /** Rentals of one customer: used by the customer's own "My rentals" screen. */
    public List<Rental> findByCustomer(int customerId) {
        return rentalRepository.findByCustomer(customerId);
    }

    public PriceQuote quote(Vehicle vehicle, LocalDate start, LocalDate end, boolean withInsurance) {
        validatePeriod(start, end);
        return pricingService.quote(vehicle, start, end, withInsurance);
    }

    /** Creates a rental. If it starts today the vehicle is handed over immediately (ACTIVE). */
    public Rental createRental(int customerId, int vehicleId, LocalDate start, LocalDate end,
                               boolean withInsurance, User createdBy) {
        Rental saved = transactions.inTransaction(() -> {
            Customer customer = loadCustomer(customerId);
            Vehicle vehicle = loadVehicle(vehicleId);
            validatePeriod(start, end);
            if (start.isBefore(today())) {
                throw new ValidationException("Start date cannot be in the past.");
            }
            checkVehicleCanBeBooked(vehicle, start, end, 0);
            checkCustomerCanRent(customer, vehicle, start, end);
            if (rentalRepository.countOpenByCustomer(customerId) >= MAX_OPEN_RENTALS_PER_CUSTOMER) {
                throw new BusinessRuleException("A customer can have at most " + MAX_OPEN_RENTALS_PER_CUSTOMER
                        + " open rentals.");
            }

            Rental rental = new Rental();
            rental.setCustomerId(customerId);
            rental.setVehicleId(vehicleId);
            rental.setCreatedByUserId(createdBy.getId());
            applyPrice(rental, vehicle, start, end, withInsurance);
            rental.setStartMileage(vehicle.getMileage());
            if (start.equals(today())) {
                rental.changeStatus(RentalStatus.ACTIVE);
                vehicleRepository.updateStatus(vehicleId, VehicleStatus.RENTED);
            }
            rentalRepository.save(rental);
            return rental;
        });
        events.rentalCreated(saved);
        return saved;
    }

    /** Changes dates or insurance of a reservation that has not started yet. */
    public Rental updateReservation(int rentalId, LocalDate start, LocalDate end, boolean withInsurance) {
        return transactions.inTransaction(() -> {
            Rental rental = loadRental(rentalId);
            if (rental.getStatus() != RentalStatus.RESERVED) {
                throw new BusinessRuleException("Only reservations can be edited. This rental is "
                        + rental.getStatus().toString().toLowerCase() + ".");
            }
            validatePeriod(start, end);
            if (start.isBefore(today())) {
                throw new ValidationException("Start date cannot be in the past.");
            }
            Vehicle vehicle = loadVehicle(rental.getVehicleId());
            Customer customer = loadCustomer(rental.getCustomerId());
            checkVehicleCanBeBooked(vehicle, start, end, rentalId);
            checkCustomerCanRent(customer, vehicle, start, end);
            applyPrice(rental, vehicle, start, end, withInsurance);
            return rentalRepository.save(rental);
        });
    }

    /** Hands over a reserved vehicle to the customer. */
    public Rental pickUp(int rentalId) {
        return transactions.inTransaction(() -> {
            Rental rental = loadRental(rentalId);
            if (today().isBefore(rental.getStartDate())) {
                throw new BusinessRuleException("This reservation starts on " + rental.getStartDate()
                        + ". The vehicle cannot be picked up earlier.");
            }
            if (!today().isBefore(rental.getPlannedEndDate())) {
                throw new BusinessRuleException("The reservation period has already ended. Cancel it instead.");
            }
            Vehicle vehicle = loadVehicle(rental.getVehicleId());
            if (!vehicle.isAvailable()) {
                throw new BusinessRuleException(vehicle.getDisplayName() + " is not available now ("
                        + vehicle.getStatus() + ").");
            }
            rental.changeStatus(RentalStatus.ACTIVE);
            rental.setStartMileage(vehicle.getMileage());
            vehicleRepository.updateStatus(vehicle.getId(), VehicleStatus.RENTED);
            return rentalRepository.save(rental);
        });
    }

    /**
     * Closes an active rental and calculates the final price.
     *
     * @param batteryLevelPercent required for electric vehicles, ignored otherwise
     */
    public ReturnSummary returnVehicle(int rentalId, LocalDate returnDate, int endMileage, Integer batteryLevelPercent) {
        ReturnSummary summary = transactions.inTransaction(() -> {
            Rental rental = loadRental(rentalId);
            if (rental.getStatus() != RentalStatus.ACTIVE) {
                throw new BusinessRuleException("Only active rentals can be returned.");
            }
            if (returnDate == null) {
                throw new ValidationException("Return date is required.");
            }
            if (returnDate.isAfter(today())) {
                throw new ValidationException("Return date cannot be in the future.");
            }
            Vehicle vehicle = loadVehicle(rental.getVehicleId());

            double lateFee = pricingService.lateFee(rental, returnDate);
            int extraKm = pricingService.extraKilometres(rental, endMileage, returnDate);
            double mileageFee = pricingService.extraMileageFee(extraKm);
            double chargingFee = 0.0;
            if (vehicle instanceof Chargeable chargeable) {
                if (batteryLevelPercent == null) {
                    throw new ValidationException("Enter the battery level of the returned electric vehicle.");
                }
                chargingFee = chargeable.calculateChargingCost(batteryLevelPercent);
            }
            double damageCharges = damageRepository.findByRental(rentalId).stream()
                    .mapToDouble(DamageReport::getChargeableAmount).sum();
            double extras = Money.round(lateFee + mileageFee + chargingFee + damageCharges);

            rental.complete(returnDate, endMileage, extras);
            rentalRepository.save(rental);

            vehicle.registerMileage(endMileage);
            boolean blocked = damageRepository.countUnrepairedBlocking(vehicle.getId()) > 0;
            vehicle.setStatus(blocked ? VehicleStatus.MAINTENANCE : VehicleStatus.AVAILABLE);
            vehicleRepository.save(vehicle);

            return new ReturnSummary(rentalId, rental.getPlannedPrice(), rental.getLateDays(returnDate), lateFee,
                    extraKm, mileageFee, chargingFee, Money.round(damageCharges), rental.getFinalPrice(),
                    vehicle.isServiceDue());
        });
        Rental rental = loadRental(rentalId);
        events.vehicleReturned(rental, summary);
        if (summary.serviceDue()) {
            events.serviceDue(loadVehicle(rental.getVehicleId()));
        }
        return summary;
    }

    public Rental cancel(int rentalId) {
        return transactions.inTransaction(() -> {
            Rental rental = loadRental(rentalId);
            boolean wasActive = rental.getStatus() == RentalStatus.ACTIVE;
            rental.changeStatus(RentalStatus.CANCELLED);
            if (wasActive) {
                vehicleRepository.updateStatus(rental.getVehicleId(), VehicleStatus.AVAILABLE);
            }
            return rentalRepository.save(rental);
        });
    }

    /** Only cancelled rentals may be deleted; completed ones are kept for reports. */
    public void delete(int rentalId) {
        Rental rental = loadRental(rentalId);
        if (rental.getStatus() != RentalStatus.CANCELLED) {
            throw new BusinessRuleException("Only cancelled rentals can be deleted. Completed rentals are kept for reports.");
        }
        rentalRepository.deleteById(rentalId);
    }

    // ---------- rules ----------

    private void checkVehicleCanBeBooked(Vehicle vehicle, LocalDate start, LocalDate end, int excludeRentalId) {
        if (vehicle.getStatus() == VehicleStatus.RETIRED) {
            throw new BusinessRuleException(vehicle.getDisplayName() + " is retired and cannot be rented.");
        }
        if (start.equals(today()) && !vehicle.isAvailable()) {
            throw new BusinessRuleException(vehicle.getDisplayName() + " is not available today ("
                    + vehicle.getStatus() + ").");
        }
        if (damageRepository.countUnrepairedBlocking(vehicle.getId()) > 0) {
            throw new BusinessRuleException(vehicle.getDisplayName() + " has unrepaired severe damage.");
        }
        if (rentalRepository.existsOverlapping(vehicle.getId(), start, end, excludeRentalId)) {
            throw new BusinessRuleException(vehicle.getDisplayName() + " is already booked for part of this period.");
        }
    }

    private void checkCustomerCanRent(Customer customer, Vehicle vehicle, LocalDate start, LocalDate end) {
        int age = customer.getAgeOn(start);
        if (age < vehicle.getMinimumDriverAge()) {
            throw new BusinessRuleException("The driver must be at least " + vehicle.getMinimumDriverAge()
                    + " years old to rent a " + vehicle.getType().getLabel().toLowerCase() + " (customer is " + age + ").");
        }
        if (!customer.isLicenseValidOn(end)) {
            throw new BusinessRuleException("The customer's driving licence expires on " + customer.getLicenseExpiry()
                    + ", before the end of the rental.");
        }
    }

    private void applyPrice(Rental rental, Vehicle vehicle, LocalDate start, LocalDate end, boolean withInsurance) {
        PriceQuote quote = pricingService.quote(vehicle, start, end, withInsurance);
        rental.setPeriod(start, end);
        rental.setWithInsurance(withInsurance);
        rental.setDailyRate(vehicle.getDailyRate());
        rental.setDeposit(quote.deposit());
        rental.setPlannedPrice(quote.total());
    }

    private void validatePeriod(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new ValidationException("Select both start and end dates.");
        }
        if (!end.isAfter(start)) {
            throw new ValidationException("End date must be after the start date.");
        }
        if (end.isAfter(start.plusDays(MAX_RENTAL_DAYS))) {
            throw new ValidationException("A rental cannot be longer than " + MAX_RENTAL_DAYS + " days.");
        }
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private Rental loadRental(int id) {
        return rentalRepository.findById(id).orElseThrow(() -> new BusinessRuleException("Rental no longer exists."));
    }

    private Vehicle loadVehicle(int id) {
        return vehicleRepository.findById(id).orElseThrow(() -> new BusinessRuleException("Vehicle no longer exists."));
    }

    private Customer loadCustomer(int id) {
        return customerRepository.findById(id).orElseThrow(() -> new BusinessRuleException("Customer no longer exists."));
    }
}
