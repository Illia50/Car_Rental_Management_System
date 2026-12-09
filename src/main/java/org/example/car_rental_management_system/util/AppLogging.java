package org.example.car_rental_management_system.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/** Configures java.util.logging to write technical errors to logs/car_rental0.log. */
public final class AppLogging {
    private AppLogging() {
    }

    public static void configure() {
        System.setProperty("java.util.logging.SimpleFormatter.format", "%1$tF %1$tT %4$-7s %3$s - %5$s%6$s%n");
        try {
            Files.createDirectories(Path.of("logs"));
            FileHandler file = new FileHandler("logs/car_rental%g.log", 1_000_000, 3, true);
            file.setFormatter(new SimpleFormatter());
            Logger root = Logger.getLogger("");
            root.addHandler(file);
            root.setLevel(Level.INFO);
        } catch (IOException e) {
            Logger.getLogger(AppLogging.class.getName()).warning("Log file not available: " + e.getMessage());
        }
    }
}
