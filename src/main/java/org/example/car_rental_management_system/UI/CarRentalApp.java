package org.example.car_rental_management_system.UI;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.dialogs.LoginDialog;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.util.AppLogging;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/** JavaFX application: initialises the database, shows the login dialog and then the main window. */
public class CarRentalApp extends Application {
    private static final Logger LOG = Logger.getLogger(CarRentalApp.class.getName());
    private AppContext ctx;

    @Override
    public void start(Stage stage) {
        AppLogging.configure();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> LOG.log(Level.SEVERE, "Uncaught error", e));
        try {
            ctx = AppContext.createDefault();
            ctx.initializeDatabase(true);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Start-up failed", e);
            UiSupport.error("The application cannot start", UiSupport.userMessage(e));
            Platform.exit();
            return;
        }
        Platform.setImplicitExit(false);
        stage.setOnCloseRequest(e -> Platform.exit());
        showLogin(stage);
    }

    private void showLogin(Stage stage) {
        stage.hide();
        Optional<User> user = new LoginDialog(ctx.getAuthService()).showAndWait();
        if (user.isEmpty()) {
            Platform.exit();
            return;
        }
        new MainWindow(ctx, user.get(), stage, () -> showLogin(stage)).show();
    }
}
