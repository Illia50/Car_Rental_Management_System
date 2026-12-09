package org.example.car_rental_management_system.models.customers;

import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.util.Validator;

import java.time.LocalDate;
import java.time.Period;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Person who rents vehicles. Validates its own contact and driving-licence data.
 */
public class Customer {
    public static final int MIN_AGE = 18;
    private static final Pattern LICENSE = Pattern.compile("^[A-Z0-9]{5,15}$");

    private int id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private LocalDate dateOfBirth;
    private String licenseNumber;
    private LocalDate licenseExpiry;

    public Customer() {
    }

    public Customer(String firstName, String lastName, String email, String phone,
                    LocalDate dateOfBirth, String licenseNumber, LocalDate licenseExpiry) {
        setFirstName(firstName);
        setLastName(lastName);
        setEmail(email);
        setPhone(phone);
        setDateOfBirth(dateOfBirth);
        setLicenseNumber(licenseNumber);
        setLicenseExpiry(licenseExpiry);
    }

    public int getAgeOn(LocalDate date) {
        return Period.between(dateOfBirth, date).getYears();
    }

    public boolean isLicenseValidOn(LocalDate date) {
        return !licenseExpiry.isBefore(date);
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = Validator.requireText(firstName, "First name", 40);
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = Validator.requireText(lastName, "Last name", 40);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = Validator.requireEmail(email);
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = Validator.requirePhone(phone);
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        Validator.requireNotAfter(dateOfBirth, LocalDate.now(), "Date of birth");
        if (Period.between(dateOfBirth, LocalDate.now()).getYears() < MIN_AGE) {
            throw new ValidationException("Customer must be at least " + MIN_AGE + " years old.");
        }
        if (dateOfBirth.isBefore(LocalDate.now().minusYears(110))) {
            throw new ValidationException("Date of birth is not realistic.");
        }
        this.dateOfBirth = dateOfBirth;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        String normalised = licenseNumber == null ? null : licenseNumber.trim().toUpperCase(Locale.ROOT);
        this.licenseNumber = Validator.requirePattern(normalised, LICENSE, "Licence number",
                "Use 5-15 letters or digits.");
    }

    public LocalDate getLicenseExpiry() {
        return licenseExpiry;
    }

    public void setLicenseExpiry(LocalDate licenseExpiry) {
        this.licenseExpiry = Validator.requireNonNull(licenseExpiry, "Licence expiry date");
    }

    @Override
    public String toString() {
        return getFullName() + " (" + email + ")";
    }
}
