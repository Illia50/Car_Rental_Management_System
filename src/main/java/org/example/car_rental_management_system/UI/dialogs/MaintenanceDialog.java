package org.example.car_rental_management_system.UI.dialogs;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.UiSupport.FilterOption;
import org.example.car_rental_management_system.models.maintenance.MaintenanceRecord;
import org.example.car_rental_management_system.models.maintenance.MaintenanceType;
import org.example.car_rental_management_system.models.users.Role;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.time.LocalDate;

/** Dialog form 6: schedule / edit maintenance work. */
public class MaintenanceDialog extends FormDialog<MaintenanceRecord> {
    private final AppContext ctx;
    private final MaintenanceRecord existing;

    private final ComboBox<Vehicle> vehicle = new ComboBox<>();
    private final ComboBox<MaintenanceType> type = new ComboBox<>();
    private final TextArea description = new TextArea();
    private final DatePicker scheduled = datePicker(LocalDate.now());
    private final ComboBox<FilterOption<User>> mechanic = new ComboBox<>();
    private final TextField cost = textField("0", "estimated cost, EUR");

    public MaintenanceDialog(Window owner, AppContext ctx, User currentUser, MaintenanceRecord existing) {
        super(owner, existing == null ? "Schedule maintenance" : "Edit maintenance",
                existing == null ? "Plan technical work for a vehicle" : existing.getVehicleDisplayName());
        this.ctx = ctx;
        this.existing = existing;

        vehicle.getItems().setAll(ctx.getVehicleService().findAll().stream()
                .filter(v -> v.getStatus() != VehicleStatus.RETIRED).toList());
        type.getItems().setAll(MaintenanceType.values());
        type.setValue(MaintenanceType.SCHEDULED_SERVICE);
        description.setPrefRowCount(3);
        description.setWrapText(true);
        mechanic.getItems().add(new FilterOption<>("Not assigned", null));
        for (User u : ctx.getUserService().findActiveByRole(Role.MECHANIC)) {
            mechanic.getItems().add(new FilterOption<>(u.getFullName(), u));
        }
        mechanic.getItems().stream().filter(o -> o.value() != null && o.value().getId() == currentUser.getId())
                .findFirst().ifPresentOrElse(mechanic::setValue, () -> mechanic.getSelectionModel().selectFirst());

        addRow("Vehicle", vehicle);
        addRow("Type of work", type);
        addRow("Description", description);
        addRow("Scheduled date", scheduled);
        addRow("Mechanic", mechanic);
        addRow("Estimated cost (EUR)", cost);

        if (existing != null) {
            vehicle.getItems().stream().filter(v -> v.getId() == existing.getVehicleId()).findFirst()
                    .ifPresent(vehicle::setValue);
            type.setValue(existing.getType());
            description.setText(existing.getDescription());
            scheduled.setValue(existing.getScheduledDate());
            cost.setText(String.valueOf(existing.getCost()));
            mechanic.getItems().stream()
                    .filter(o -> o.value() != null && existing.getMechanicId() != null
                            && o.value().getId() == existing.getMechanicId())
                    .findFirst().ifPresent(mechanic::setValue);
        }
    }

    @Override
    protected MaintenanceRecord submit() {
        MaintenanceRecord m = new MaintenanceRecord();
        if (existing != null) {
            m.setId(existing.getId());
        }
        m.setVehicleId(selected(vehicle, "Vehicle").getId());
        m.setType(selected(type, "Type of work"));
        m.setDescription(description.getText());
        m.setScheduledDate(date(scheduled, "Scheduled date"));
        User assigned = mechanic.getValue() == null ? null : mechanic.getValue().value();
        m.setMechanicId(assigned == null ? null : assigned.getId());
        m.setCost(parseDouble(cost, "Cost"));
        return ctx.getMaintenanceService().save(m);
    }
}
