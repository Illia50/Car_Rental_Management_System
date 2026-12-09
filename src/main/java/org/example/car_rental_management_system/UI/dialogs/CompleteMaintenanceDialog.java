package org.example.car_rental_management_system.UI.dialogs;

import org.example.car_rental_management_system.models.maintenance.MaintenanceRecord;
import org.example.car_rental_management_system.services.MaintenanceService;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.time.LocalDate;

/** Dialog form 7: complete maintenance work with its final cost. */
public class CompleteMaintenanceDialog extends FormDialog<Boolean> {
    private final MaintenanceService maintenanceService;
    private final MaintenanceRecord record;
    private final DatePicker completed = datePicker(LocalDate.now());
    private final TextField cost;

    public CompleteMaintenanceDialog(Window owner, MaintenanceService maintenanceService, MaintenanceRecord record) {
        super(owner, "Complete maintenance", record.getType() + ": " + record.getVehicleDisplayName());
        this.maintenanceService = maintenanceService;
        this.record = record;
        this.cost = textField(String.valueOf(record.getCost()), "final cost, EUR");
        addRow("Completion date", completed);
        addRow("Final cost (EUR)", cost);
        setOkText("Complete");
    }

    @Override
    protected Boolean submit() {
        maintenanceService.complete(record.getId(), date(completed, "Completion date"), parseDouble(cost, "Final cost"));
        return Boolean.TRUE;
    }
}
