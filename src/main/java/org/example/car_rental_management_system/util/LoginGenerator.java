package org.example.car_rental_management_system.util;

import java.text.Normalizer;
import java.util.function.Predicate;

/**
 * Generates login data as the assignment requires: login = first name, password = last name.
 * Letters with accents are reduced to plain Latin letters ("Šarūnas" becomes "Sarunas"), other characters
 * are dropped. If the first name is already taken, a number is added: "Andrii", "Andrii2", "Andrii3"...
 */
public final class LoginGenerator {
    private LoginGenerator() {
    }

    public static String username(String firstName, Predicate<String> isTaken) {
        String base = Normalizer.normalize(Validator.requireText(firstName, "First name", 40), Normalizer.Form.NFD)
                .replaceAll("[^A-Za-z0-9]", "");
        if (base.length() < 2) {
            base = base + "user";
        }
        if (base.length() > 26) {
            base = base.substring(0, 26);
        }
        String candidate = base;
        for (int n = 2; isTaken.test(candidate); n++) {
            candidate = base + n;
        }
        return candidate;
    }

    public static String password(String lastName) {
        return Validator.requireText(lastName, "Last name", 40);
    }
}
