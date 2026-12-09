package org.example.car_rental_management_system.UI.views;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.UiSupport;
import org.example.car_rental_management_system.UI.UiSupport.FilterOption;
import org.example.car_rental_management_system.UI.dialogs.RentalDialog;
import org.example.car_rental_management_system.UI.dialogs.ReturnVehicleDialog;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.RentalFilter;
import org.example.car_rental_management_system.models.rentals.RentalStatus;
import org.example.car_rental_management_system.models.rentals.ReturnSummary;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.util.Money;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.util.List;

/** Rentals: create, edit reservation, pick up, return, cancel and delete cancelled ones. */
public class RentalView extends AbstractCrudView<Rental> {
    private final TextField search = searchField("Search by customer or vehicle");
    private final ComboBox<FilterOption<RentalStatus>> statusFilter =
            UiSupport.enumFilter("All statuses", RentalStatus.values());
    private final DatePicker from = UiSupport.datePicker(null);
    private final DatePicker to = UiSupport.datePicker(null);
    private final CheckBox overdueOnly = new CheckBox("Overdue only");

    public RentalView(AppContext ctx, User user) {
        super(ctx, user);
        initialize();
    }

    @Override
    protected void configureColumns() {
        column("ID", Rental::getId, 45);
        column("Customer", Rental::getCustomerName, 150);
        column("Vehicle", Rental::getVehicleDisplayName, 200);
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
        Button clear = new Button("Clear dates");
        clear.setOnAction(e -> {
            from.setValue(null);
            to.setValue(null);
        });
        filterBar.getChildren().addAll(search, statusFilter, new Label("Start from"), from, new Label("to"), to, clear,
                overdueOnly);
        refreshOnChange(statusFilter);
        from.valueProperty().addListener((o, a, b) -> refresh());
        to.valueProperty().addListener((o, a, b) -> refresh());
        overdueOnly.selectedProperty().addListener((o, a, b) -> refresh());
    }

    @Override
    protected void configureActions() {
        addButton("New rental", this::create).getStyleClass().add("primary");
        addSelectionButton("Edit reservation", this::edit);
        addSelectionButton("Pick up", this::pickUp);
        addSelectionButton("Return vehicle", this::returnVehicle).getStyleClass().add("primary");
        addSelectionButton("Cancel rental", this::cancel);
        addSelectionButton("Delete", this::delete).getStyleClass().add("danger");
    }

    @Override
    protected List<Rental> loadData() {
        return ctx.getRentalService().search(new RentalFilter(search.getText(), UiSupport.value(statusFilter),
                from.getValue(), to.getValue(), overdueOnly.isSelected(), LocalDate.now()));
    }

    @Override
    protected String rowStyleClass(Rental r) {
        if (r.isOverdue(LocalDate.now())) {
            return "row-warning";
        }
        return r.getStatus() == RentalStatus.CANCELLED ? "row-muted" : null;
    }

    @Override
    protected boolean sameRow(Rental a, Rental b) {
        return a.getId() == b.getId();
    }

    private void create() {
        new RentalDialog(window(), ctx, user, null).showAndWait().ifPresent(r -> {
            refresh();
            UiSupport.info("Rental #" + r.getId() + " created", "Status: " + r.getStatus() + "\nPrice: "
                    + Money.format(r.getPlannedPrice()) + "\nDeposit to collect: " + Money.format(r.getDeposit()));
        });
    }

    private void edit(Rental r) {
        new RentalDialog(window(), ctx, user, r).showAndWait().ifPresent(saved -> refresh());
    }

    private void pickUp(Rental r) {
        ctx.getRentalService().pickUp(r.getId());
        refresh();
        UiSupport.info("Vehicle handed over", r.getVehicleDisplayName() + " is now rented by " + r.getCustomerName()
                + ".\nCollect the deposit of " + Money.format(r.getDeposit()) + ".");
    }

    private void returnVehicle(Rental r) {
        if (r.getStatus() != RentalStatus.ACTIVE) {
            UiSupport.warn("Only active rentals can be returned.");
            return;
        }
        Vehicle vehicle = ctx.getVehicleService().findById(r.getVehicleId());
        new ReturnVehicleDialog(window(), ctx.getRentalService(), r, vehicle).showAndWait().ifPresent(summary -> {
            refresh();
            showSummary(summary);
        });
    }

    private void showSummary(ReturnSummary s) {
        UiSupport.info("Rental #" + s.rentalId() + " closed", String.format("""
                        Agreed price:          %s
                        Late return (%d day(s)): %s
                        Extra kilometres (%d km): %s
                        Charging fee:          %s
                        Damage charges:        %s
                        ------------------------------
                        FINAL PRICE:           %s%s""",
                Money.format(s.plannedPrice()), s.lateDays(), Money.format(s.lateFee()), s.extraKm(),
                Money.format(s.extraMileageFee()), Money.format(s.chargingFee()), Money.format(s.damageCharges()),
                Money.format(s.finalPrice()), s.serviceDue() ? "\n\nNote: the vehicle is now due for service." : ""));
    }

    private void cancel(Rental r) {
        if (UiSupport.confirm("Cancel rental #" + r.getId() + "?", r.getCustomerName() + " - "
                + r.getVehicleDisplayName())) {
            ctx.getRentalService().cancel(r.getId());
            refresh();
        }
    }

    private void delete(Rental r) {
        if (UiSupport.confirm("Delete rental #" + r.getId() + "?", "Only cancelled rentals can be deleted.")) {
            ctx.getRentalService().delete(r.getId());
            refresh();
        }
    }
}
