package org.example.car_rental_management_system.UI.dialogs;

import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.services.AuthService;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.VBox;
import javafx.scene.control.TextField;

/** Dialog form 1: login. Returns the authenticated user, or empty when cancelled. */
public class LoginDialog extends FormDialog<User> {
    private final AuthService authService;
    private final TextField username = textField("", "username");
    private final PasswordField password = new PasswordField();

    public LoginDialog(AuthService authService) {
        super(null, "Car Rental Management System", "Sign in to continue");
        this.authService = authService;
        password.setPromptText("password");
        addRow("Username", username);
        addRow("Password", password);
        setOkText("Sign in");
        getDialogPane().getStyleClass().add("login-pane");
        Label brand = new Label("Car Rental Management System");
        brand.getStyleClass().add("brand");
        Label hint = new Label("Sign in to continue");
        hint.getStyleClass().add("muted");
        VBox header = new VBox(brand, hint);
        header.getStyleClass().addAll("header-panel", "login-header");
        getDialogPane().setHeader(header);
        Platform.runLater(username::requestFocus);
    }

    @Override
    protected User submit() {
        try {
            return authService.login(username.getText(), password.getText());
        } catch (RuntimeException e) {
            password.clear();
            throw e;
        }
    }
}
