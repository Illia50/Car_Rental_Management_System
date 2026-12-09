package org.example.car_rental_management_system.UI.dialogs;

import org.example.car_rental_management_system.models.users.Role;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.services.UserService;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Window;

/**
 * Dialog form: register or edit an administrator / manager / mechanic account (administrator only).
 * The login and the password are not typed in: login = first name, password = last name.
 */
public class UserDialog extends FormDialog<User> {
    private final UserService userService;
    private final User existing;

    private final TextField firstName = textField("", "e.g. Oksana");
    private final TextField lastName = textField("", "e.g. Hrytsenko");
    private final ComboBox<Role> role = new ComboBox<>();
    private final CheckBox active = new CheckBox("Account is active");
    private final Label loginPreview = new Label();

    public UserDialog(Window owner, UserService userService, User existing) {
        super(owner, existing == null ? "New user" : "Edit user",
                existing == null ? "Register an administrator, a manager or a mechanic" : "Login: " + existing.getUsername());
        this.userService = userService;
        this.existing = existing;
        active.setSelected(true);
        loginPreview.getStyleClass().add("muted");
        addRow("First name", firstName);
        addRow("Last name", lastName);
        addRow("Role", role);
        addRow("", active);
        addRow("Login data", loginPreview);

        if (existing == null) {
            role.getItems().setAll(Role.ADMIN, Role.MANAGER, Role.MECHANIC);
            role.setValue(Role.MANAGER);
            active.setDisable(true);
            firstName.textProperty().addListener((o, a, b) -> updatePreview());
            lastName.textProperty().addListener((o, a, b) -> updatePreview());
            updatePreview();
        } else {
            String[] parts = existing.getFullName().split(" ", 2);
            firstName.setText(parts[0]);
            lastName.setText(parts.length > 1 ? parts[1] : "");
            boolean customer = existing.getRole() == Role.CUSTOMER;
            role.getItems().setAll(customer ? new Role[]{Role.CUSTOMER} : new Role[]{Role.ADMIN, Role.MANAGER, Role.MECHANIC});
            role.setValue(existing.getRole());
            active.setSelected(existing.isActive());
            // a customer's name is edited in the Customers tab, so that both tables stay the same
            firstName.setDisable(customer);
            lastName.setDisable(customer);
            role.setDisable(customer);
            loginPreview.setText("Login " + existing.getUsername() + " stays the same; the password is not changed");
        }
    }

    private void updatePreview() {
        String first = firstName.getText().isBlank() ? "<first name>" : firstName.getText().trim();
        String last = lastName.getText().isBlank() ? "<last name>" : lastName.getText().trim();
        loginPreview.setText("Login: " + first + "   Password: " + last + "   (a number is added if the login is taken)");
    }

    @Override
    protected User submit() {
        if (existing == null) {
            return userService.createStaff(firstName.getText(), lastName.getText(), selected(role, "Role"));
        }
        return userService.updateUser(existing.getId(), firstName.getText(), lastName.getText(),
                selected(role, "Role"), active.isSelected());
    }
}
