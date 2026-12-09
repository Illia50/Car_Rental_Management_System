package org.example.car_rental_management_system;

import org.example.car_rental_management_system.UI.CarRentalApp;
import javafx.application.Application;

/**
 * Entry point. A separate launcher class (not extending Application) lets the shaded jar
 * start JavaFX from the class path with {@code java -jar car-rental.jar}.
 */
public class CarRentalLauncher {
    public static void main(String[] args) {
        Application.launch(CarRentalApp.class, args);
    }
}
