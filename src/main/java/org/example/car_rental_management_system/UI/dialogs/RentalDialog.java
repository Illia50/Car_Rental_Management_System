package org.example.car_rental_management_system.UI.dialogs;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.models.payment.PriceQuote;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.util.Money;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.stage.Window;

import java.time.LocalDate;

/**
 * Dialog form 4: new rental / edit reservation. Shows a live price quote calculated by the
 * vehicle's own pricing rules and the duration-based pricing strategy.
 */
public class RentalDialog extends FormDialog<Rental> {
    private final AppContext ctx;
    private final User user;
    private final Rental existing;

    private final ComboBox<Customer> customer = new ComboBox<>();
    private final ComboBox<Vehicle> vehicle = new ComboBox<>();
    private final DatePicker start = datePicker(LocalDate.now());
    private final DatePicker end = datePicker(LocalDate.now().plusDays(3));
    private final CheckBox insurance = new CheckBox("Full insurance (price per day depends on vehicle type)");
    private final Label quote = new Label();

    public RentalDialog(Window owner, AppContext ctx, User user, Rental existing) {
        super(owner, existing == null ? "New rental" : "Edit reservation",
                existing == null ? "Create a rental or a reservation" : "Reservation #" + existing.getId());
        this.ctx = ctx;
        this.user = user;
        this.existing = existing;

        customer.getItems().setAll(ctx.getCustomerService().findAll());
        vehicle.getItems().setAll(ctx.getVehicleService().findRentable());
        quote.getStyleClass().add("quote-box");
        quote.setMaxWidth(Double.MAX_VALUE);
        quote.setWrapText(true);
        quote.setMinHeight(150);
        quote.setAlignment(Pos.TOP_LEFT);

        addRow("Customer", customer);
        addRow("Vehicle", vehicle);
        addRow("Start date", start);
        addRow("Planned return date", end);
        addRow("Insurance", insurance);
        addFullWidth(quote);

        if (existing != null) {
            customer.getItems().stream().filter(c -> c.getId() == existing.getCustomerId()).findFirst()
                    .ifPresent(customer::setValue);
            ctx.getVehicleService().findAll().stream().filter(v -> v.getId() == existing.getVehicleId()).findFirst()
                    .ifPresent(v -> {
                        if (!vehicle.getItems().contains(v)) {
                            vehicle.getItems().add(v);
                        }
                        vehicle.setValue(v);
                    });
            customer.setDisable(true);
            vehicle.setDisable(true);
            start.setValue(existing.getStartDate());
            end.setValue(existing.getPlannedEndDate());
            insurance.setSelected(existing.isWithInsurance());
            setOkText("Save changes");
        } else {
            setOkText("Create rental");
        }
        vehicle.valueProperty().addListener((o, a, b) -> updateQuote());
        start.valueProperty().addListener((o, a, b) -> updateQuote());
        end.valueProperty().addListener((o, a, b) -> updateQuote());
        insurance.selectedProperty().addListener((o, a, b) -> updateQuote());
        updateQuote();
    }

    private void updateQuote() {
        Vehicle v = vehicle.getValue();
        if (v == null) {
            quote.setText("Select a vehicle to see the price.");
            return;
        }
        try {
            PriceQuote q = ctx.getRentalService().quote(v, start.getValue(), end.getValue(), insurance.isSelected());
            quote.setText(String.format("""
                            %s  |  %s  |  %d day(s)  |  %s
                            Base price:      %s
                            Discount:       -%s
                            Insurance:       %s
                            TOTAL:           %s
                            Deposit (refundable): %s   |   Minimum driver age: %d""",
                    v.getType().getLabel(), v.getSpecificationSummary(), q.days(), q.strategyName(),
                    Money.format(q.basePrice()), Money.format(q.discount()), Money.format(q.insurance()),
                    Money.format(q.total()), Money.format(q.deposit()), v.getMinimumDriverAge()));
        } catch (RuntimeException e) {
            quote.setText(e.getMessage());
        }
    }

    @Override
    protected Rental submit() {
        LocalDate from = date(start, "Start date");
        LocalDate to = date(end, "Planned return date");
        if (existing != null) {
            return ctx.getRentalService().updateReservation(existing.getId(), from, to, insurance.isSelected());
        }
        return ctx.getRentalService().createRental(selected(customer, "Customer").getId(),
                selected(vehicle, "Vehicle").getId(), from, to, insurance.isSelected(), user);
    }
}
