package org.example.car_rental_management_system.UI.views;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.UiSupport;
import org.example.car_rental_management_system.UI.UiSupport.FilterOption;
import org.example.car_rental_management_system.UI.dialogs.CustomerDialog;
import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.models.users.User;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.util.List;

public class CustomerView extends AbstractCrudView<Customer> {
    private final TextField search = searchField("Search by name, e-mail, phone or licence");
    private final ComboBox<FilterOption<Boolean>> licenseFilter =
            UiSupport.booleanFilter("All licences", "Valid licence", "Expired licence");

    public CustomerView(AppContext ctx, User user) {
        super(ctx, user);
        initialize();
    }

    @Override
    protected void configureColumns() {
        column("ID", Customer::getId, 45);
        column("Name", Customer::getFullName, 170);
        column("E-mail", Customer::getEmail, 210);
        column("Phone", Customer::getPhone, 120);
        column("Age", c -> c.getAgeOn(LocalDate.now()), 50);
        column("Licence no.", Customer::getLicenseNumber, 110);
        column("Licence valid until", c -> UiSupport.date(c.getLicenseExpiry()), 130);
    }

    @Override
    protected void configureFilters() {
        filterBar.getChildren().addAll(search, licenseFilter);
        refreshOnChange(licenseFilter);
    }

    @Override
    protected void configureActions() {
        addButton("Add customer", this::add).getStyleClass().add("primary");
        addSelectionButton("Edit", this::edit);
        addSelectionButton("Delete", this::delete).getStyleClass().add("danger");
        onDoubleClick(this::edit);
    }

    @Override
    protected List<Customer> loadData() {
        return ctx.getCustomerService().search(search.getText(), UiSupport.value(licenseFilter));
    }

    @Override
    protected String rowStyleClass(Customer c) {
        return c.isLicenseValidOn(LocalDate.now()) ? null : "row-warning";
    }

    @Override
    protected boolean sameRow(Customer a, Customer b) {
        return a.getId() == b.getId();
    }

    private void add() {
        new CustomerDialog(window(), ctx.getCustomerService(), null).showAndWait().ifPresent(c -> {
            refresh();
            ctx.getUserService().findByCustomer(c.getId()).ifPresent(account -> UiSupport.info("Customer registered",
                    c.getFullName() + " can now log in and see their rentals.\nLogin: " + account.getUsername()
                            + "\nPassword: " + c.getLastName()));
        });
    }

    private void edit(Customer c) {
        new CustomerDialog(window(), ctx.getCustomerService(), c).showAndWait().ifPresent(saved -> refresh());
    }

    private void delete(Customer c) {
        if (UiSupport.confirm("Delete customer " + c.getFullName() + "?", "The customer's login is deleted too. This cannot be undone.")) {
            ctx.getCustomerService().delete(c.getId());
            refresh();
        }
    }
}
