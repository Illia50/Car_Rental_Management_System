package org.example.car_rental_management_system.util;

import java.util.Locale;

/** Rounding and formatting of euro amounts. */
public final class Money {
    private Money() {
    }

    public static double round(double amount) {
        return Math.round(amount * 100.0) / 100.0;
    }

    public static String format(double amount) {
        return String.format(Locale.ROOT, "%.2f EUR", amount);
    }
}
