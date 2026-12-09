package org.example.car_rental_management_system.UI.views;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.UiSupport;
import org.example.car_rental_management_system.UI.UiSupport.FilterOption;
import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.RentalStatus;
import org.example.car_rental_management_system.models.users.CustomerAccount;
import org.example.car_rental_management_system.models.users.User;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;

import java.time.LocalDate;
import java.util.List;

/** Customer role: own profile and own rentals, read only. Other customers' data is never loaded. */
public class MyRentalsView extends AbstractCrudView<Rental> {
    private final ComboBox<FilterOption<RentalStatus>> statusFilter =
            UiSupport.enumFilter("All statuses", RentalStatus.values());
    private final int customerId;

    public MyRentalsView(AppContext ctx, User user) {
        super(ctx, user);
        if (!(user instanceof CustomerAccount account) || account.getCustomerId() == null) {
            throw new IllegalArgumentException("My rentals is only for customer accounts");
        }
        this.customerId = account.getCustomerId();
        initialize();
    }

    @Override
    protected void configureColumns() {
        column("ID", Rental::getId, 45);
        column("Vehicle", Rental::getVehicleDisplayName, 230);
        column("Start", r -> UiSupport.date(r.getStartDate()), 90);
        column("Planned end", r -> UiSupport.date(r.getPlannedEndDate()), 90);
        column("Returned", r -> UiSupport.date(r.getActualReturnDate()), 90);
        column("Days", Rental::getPlannedDays, 45);
        column("Insurance", r -> r.isWithInsurance() ? "Yes" : "No", 70);
        column("Agreed price", r -> UiSupport.money(r.getPlannedPrice()), 95);
        column("Final price", r -> UiSupport.money(r.getFinalPrice()), 95);
        column("Status", r -> r.isOverdue(LocalDate.now()) ? "OVERDUE" : r.getStatus().toString(), 85);
    }

    @Override
    protected void configureFilters() {
        filterBar.getChildren().add(statusFilter);
        refreshOnChange(statusFilter);
    }

    @Override
    protected void configureActions() {
        Label profile = new Label(ctx.getCustomerService().findById(customerId).map(MyRentalsView::profileText)
                .orElse("Customer profile not found"));
        profile.getStyleClass().add("muted");
        actionBar.getChildren().add(profile);
    }

    @Override
    protected List<Rental> loadData() {
        RentalStatus status = UiSupport.value(statusFilter);
        return ctx.getRentalService().findByCustomer(customerId).stream()
                .filter(r -> status == null || r.getStatus() == status).toList();
    }

    @Override
    protected boolean sameRow(Rental a, Rental b) {
        return a.getId() == b.getId();
    }

    private static String profileText(Customer c) {
        return c.getFullName() + "   |   " + c.getEmail() + "   |   " + c.getPhone() + "   |   Licence "
                + c.getLicenseNumber() + ", valid until " + UiSupport.date(c.getLicenseExpiry());
    }
}
