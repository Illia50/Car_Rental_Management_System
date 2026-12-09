package org.example.car_rental_management_system.util;

import org.example.car_rental_management_system.exceptions.ValidationException;

import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Small set of reusable validation rules used by model setters.
 * Every method throws {@link ValidationException} with a user-friendly message.
 */
public final class Validator {
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)*\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9 ]{7,16}$");

    private Validator() {
    }

    public static String requireText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " is required.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(fieldName + " must not be longer than " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String requirePattern(String value, Pattern pattern, String fieldName, String hint) {
        String text = requireText(value, fieldName, 100);
        if (!pattern.matcher(text).matches()) {
            throw new ValidationException(fieldName + " is not valid. " + hint);
        }
        return text;
    }

    public static String requireEmail(String value) {
        return requirePattern(value, EMAIL, "E-mail", "Example: name@example.com").toLowerCase();
    }

    public static String requirePhone(String value) {
        return requirePattern(value, PHONE, "Phone", "Use digits only, e.g. +370 600 12345.");
    }

    public static double requirePositive(double value, String fieldName) {
        if (Double.isNaN(value) || value <= 0) {
            throw new ValidationException(fieldName + " must be greater than 0.");
        }
        return value;
    }

    public static double requireNonNegative(double value, String fieldName) {
        if (Double.isNaN(value) || value < 0) {
            throw new ValidationException(fieldName + " cannot be negative.");
        }
        return value;
    }

    public static int requireRange(int value, int min, int max, String fieldName) {
        if (value < min || value > max) {
            throw new ValidationException(fieldName + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    public static double requireRange(double value, double min, double max, String fieldName) {
        if (Double.isNaN(value) || value < min || value > max) {
            throw new ValidationException(fieldName + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    public static <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value;
    }

    public static LocalDate requireNotAfter(LocalDate date, LocalDate limit, String fieldName) {
        requireNonNull(date, fieldName);
        if (date.isAfter(limit)) {
            throw new ValidationException(fieldName + " cannot be later than " + limit + ".");
        }
        return date;
    }
}
