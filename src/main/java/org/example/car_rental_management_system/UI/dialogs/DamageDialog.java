package org.example.car_rental_management_system.UI.dialogs;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.UiSupport.FilterOption;
import org.example.car_rental_management_system.models.damages.DamageReport;
import org.example.car_rental_management_system.models.damages.DamageSeverity;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.RentalStatus;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.time.LocalDate;

/** Dialog form 8: report / edit vehicle damage. */
public class DamageDialog extends FormDialog<DamageReport> {
    private final AppContext ctx;
    private final DamageReport existing;

    private final ComboBox<Vehicle> vehicle = new ComboBox<>();
    private final ComboBox<FilterOption<Rental>> rental = new ComboBox<>();
    private final DatePicker reported = datePicker(LocalDate.now());
    private final ComboBox<DamageSeverity> severity = new ComboBox<>();
    private final TextArea description = new TextArea();
    private final TextField repairCost = textField("0", "EUR");
    private final CheckBox charged = new CheckBox("Charge the customer (added to the rental's final price)");
    private final CheckBox repaired = new CheckBox("Already repaired");

    public DamageDialog(Window owner, AppContext ctx, DamageReport existing) {
        super(owner, existing == null ? "Report damage" : "Edit damage report",
                existing == null ? "Record damage found on a vehicle" : existing.getVehicleDisplayName());
        this.ctx = ctx;
        this.existing = existing;

        vehicle.getItems().setAll(ctx.getVehicleService().findAll());
        severity.getItems().setAll(DamageSeverity.values());
        severity.setValue(DamageSeverity.MINOR);
        description.setPrefRowCount(3);
        description.setWrapText(true);

        addRow("Vehicle", vehicle);
        addRow("During rental", rental);
        addRow("Reported on", reported);
        addRow("Severity", severity);
        addRow("Description", description);
        addRow("Repair cost (EUR)", repairCost);
        addRow("", charged);
        if (existing != null) {
            addRow("", repaired);
        }
        vehicle.valueProperty().addListener((o, a, b) -> loadRentals());

        if (existing != null) {
            vehicle.getItems().stream().filter(v -> v.getId() == existing.getVehicleId()).findFirst()
                    .ifPresent(vehicle::setValue);
            rental.getItems().stream().filter(r -> r.value() != null && existing.getRentalId() != null
                    && r.value().getId() == existing.getRentalId()).findFirst().ifPresent(rental::setValue);
            reported.setValue(existing.getReportedDate());
            severity.setValue(existing.getSeverity());
            description.setText(existing.getDescription());
            repairCost.setText(String.valueOf(existing.getRepairCost()));
            charged.setSelected(existing.isChargedToCustomer());
            repaired.setSelected(existing.isRepaired());
        } else {
            loadRentals();
        }
    }

    private void loadRentals() {
        rental.getItems().setAll(new FilterOption<>("Not linked to a rental", null));
        Vehicle v = vehicle.getValue();
        if (v != null) {
            for (Rental r : ctx.getRentalService().findByVehicle(v.getId())) {
                if (r.getStatus() == RentalStatus.ACTIVE || r.getStatus() == RentalStatus.COMPLETED) {
                    rental.getItems().add(new FilterOption<>("#" + r.getId() + " " + r.getCustomerName() + " ("
                            + r.getStartDate() + " - " + r.getPlannedEndDate() + ", " + r.getStatus() + ")", r));
                }
            }
        }
        rental.getSelectionModel().select(rental.getItems().size() > 1 && rental.getItems().get(1).value().getStatus()
                == RentalStatus.ACTIVE ? 1 : 0);
    }

    @Override
    protected DamageReport submit() {
        DamageReport d = new DamageReport();
        if (existing != null) {
            d.setId(existing.getId());
        }
        d.setVehicleId(selected(vehicle, "Vehicle").getId());
        Rental r = rental.getValue() == null ? null : rental.getValue().value();
        d.setRentalId(r == null ? null : r.getId());
        d.setReportedDate(date(reported, "Reported date"));
        d.setSeverity(selected(severity, "Severity"));
        d.setDescription(description.getText());
        d.setRepairCost(parseDouble(repairCost, "Repair cost"));
        d.setChargedToCustomer(charged.isSelected());
        d.setRepaired(repaired.isSelected());
        return ctx.getDamageService().save(d);
    }
}
