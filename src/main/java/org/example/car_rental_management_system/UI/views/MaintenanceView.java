package org.example.car_rental_management_system.UI.views;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.UiSupport;
import org.example.car_rental_management_system.UI.UiSupport.FilterOption;
import org.example.car_rental_management_system.UI.dialogs.CompleteMaintenanceDialog;
import org.example.car_rental_management_system.UI.dialogs.MaintenanceDialog;
import org.example.car_rental_management_system.models.maintenance.MaintenanceRecord;
import org.example.car_rental_management_system.models.maintenance.MaintenanceType;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.stream.Collectors;

public class MaintenanceView extends AbstractCrudView<MaintenanceRecord> {
    private final TextField search = searchField("Search by vehicle or description");
    private final ComboBox<FilterOption<Boolean>> completedFilter =
            UiSupport.booleanFilter("All records", "Completed", "Open (scheduled / in progress)");
    private final ComboBox<FilterOption<MaintenanceType>> typeFilter =
            UiSupport.enumFilter("All types of work", MaintenanceType.values());

    public MaintenanceView(AppContext ctx, User user) {
        super(ctx, user);
        initialize();
    }

    @Override
    protected void configureColumns() {
        column("ID", MaintenanceRecord::getId, 45);
        column("Vehicle", MaintenanceRecord::getVehicleDisplayName, 210);
        column("Type", MaintenanceRecord::getType, 130);
        column("Description", MaintenanceRecord::getDescription, 230);
        column("Scheduled", m -> UiSupport.date(m.getScheduledDate()), 90);
        column("Completed", m -> UiSupport.date(m.getCompletedDate()), 90);
        column("Mechanic", m -> m.getMechanicName() == null ? "" : m.getMechanicName(), 120);
        column("Cost", m -> UiSupport.money(m.getCost()), 85);
        column("Status", MaintenanceRecord::getStatusLabel, 90);
    }

    @Override
    protected void configureFilters() {
        filterBar.getChildren().addAll(search, completedFilter, typeFilter);
        refreshOnChange(completedFilter, typeFilter);
    }

    @Override
    protected void configureActions() {
        addButton("Schedule work", this::add).getStyleClass().add("primary");
        addSelectionButton("Edit", this::edit);
        addSelectionButton("Start work", this::start);
        addSelectionButton("Complete", this::complete).getStyleClass().add("primary");
        addSelectionButton("Delete", this::delete).getStyleClass().add("danger");
        addButton("Vehicles due for service", this::showServiceDue);
        onDoubleClick(this::edit);
    }

    @Override
    protected List<MaintenanceRecord> loadData() {
        return ctx.getMaintenanceService().search(search.getText(), UiSupport.value(completedFilter),
                UiSupport.value(typeFilter));
    }

    @Override
    protected String rowStyleClass(MaintenanceRecord m) {
        if (m.isCompleted()) {
            return "row-muted";
        }
        return m.isInProgress() ? "row-warning" : null;
    }

    @Override
    protected boolean sameRow(MaintenanceRecord a, MaintenanceRecord b) {
        return a.getId() == b.getId();
    }

    private void add() {
        new MaintenanceDialog(window(), ctx, user, null).showAndWait().ifPresent(m -> refresh());
    }

    private void edit(MaintenanceRecord m) {
        new MaintenanceDialog(window(), ctx, user, m).showAndWait().ifPresent(saved -> refresh());
    }

    private void start(MaintenanceRecord m) {
        ctx.getMaintenanceService().startWork(m.getId());
        refresh();
        UiSupport.info("Work started", m.getVehicleDisplayName() + " is now in maintenance and cannot be rented.");
    }

    private void complete(MaintenanceRecord m) {
        new CompleteMaintenanceDialog(window(), ctx.getMaintenanceService(), m).showAndWait()
                .ifPresent(done -> refresh());
    }

    private void delete(MaintenanceRecord m) {
        if (UiSupport.confirm("Delete maintenance record #" + m.getId() + "?", m.getDescription())) {
            ctx.getMaintenanceService().delete(m.getId());
            refresh();
        }
    }

    private void showServiceDue() {
        List<Vehicle> due = ctx.getVehicleService().findServiceDue();
        UiSupport.info(due.size() + " vehicle(s) due for service", due.isEmpty() ? "No vehicle needs service now."
                : due.stream().map(v -> v.getDisplayName() + " - " + v.getKmSinceLastService()
                        + " km since last service (interval " + v.getServiceIntervalKm() + " km)")
                .collect(Collectors.joining("\n")));
    }
}
