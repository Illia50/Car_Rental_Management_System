package org.example.car_rental_management_system.UI.views;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.UiSupport;
import org.example.car_rental_management_system.UI.dialogs.UserDialog;
import org.example.car_rental_management_system.UI.UiSupport.FilterOption;
import org.example.car_rental_management_system.models.users.Role;
import org.example.car_rental_management_system.models.users.User;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

import java.util.List;

/** User accounts (administrator only). */
public class UserView extends AbstractCrudView<User> {
    private final TextField search = searchField("Search by login or name");
    private final ComboBox<FilterOption<Role>> roleFilter = UiSupport.enumFilter("All roles", Role.values());

    public UserView(AppContext ctx, User user) {
        super(ctx, user);
        initialize();
    }

    @Override
    protected void configureColumns() {
        column("ID", User::getId, 45);
        column("Login", User::getUsername, 130);
        column("Full name", User::getFullName, 200);
        column("Role", u -> u.getRole().getLabel(), 130);
        column("Active", u -> u.isActive() ? "Yes" : "No", 70);
    }

    @Override
    protected void configureFilters() {
        filterBar.getChildren().addAll(search, roleFilter);
        refreshOnChange(roleFilter);
    }

    @Override
    protected void configureActions() {
        addButton("Add user", this::add).getStyleClass().add("primary");
        addSelectionButton("Edit", this::edit);
        addSelectionButton("Reset password", this::resetPassword);
        addSelectionButton("Delete", this::delete).getStyleClass().add("danger");
        onDoubleClick(this::edit);
    }

    @Override
    protected List<User> loadData() {
        String text = search.getText() == null ? "" : search.getText().trim().toLowerCase();
        Role role = UiSupport.value(roleFilter);
        return ctx.getUserService().findAll().stream()
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> text.isEmpty() || u.getUsername().toLowerCase().contains(text)
                        || u.getFullName().toLowerCase().contains(text))
                .toList();
    }

    @Override
    protected String rowStyleClass(User u) {
        return u.isActive() ? null : "row-muted";
    }

    @Override
    protected boolean sameRow(User a, User b) {
        return a.getId() == b.getId();
    }

    private void add() {
        new UserDialog(window(), ctx.getUserService(), null).showAndWait().ifPresent(u -> {
            refresh();
            UiSupport.info("Account created", u.getFullName() + " can now log in.\nLogin: " + u.getUsername()
                    + "\nPassword: " + lastName(u));
        });
    }

    private void resetPassword(User u) {
        if (UiSupport.confirm("Reset the password of " + u.getUsername() + "?",
                "The password becomes the last name again: " + lastName(u))) {
            ctx.getUserService().resetPassword(u.getId(), lastName(u));
            UiSupport.info("Password reset", "Login: " + u.getUsername() + "\nPassword: " + lastName(u));
        }
    }

    private static String lastName(User u) {
        String[] parts = u.getFullName().split(" ", 2);
        return parts.length > 1 ? parts[1] : parts[0];
    }

    private void edit(User u) {
        new UserDialog(window(), ctx.getUserService(), u).showAndWait().ifPresent(saved -> refresh());
    }

    private void delete(User u) {
        if (UiSupport.confirm("Delete user " + u.getUsername() + "?", "This cannot be undone.")) {
            ctx.getUserService().deleteUser(u.getId(), user);
            refresh();
        }
    }
}
