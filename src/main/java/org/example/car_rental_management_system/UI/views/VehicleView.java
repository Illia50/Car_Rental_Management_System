package org.example.car_rental_management_system.UI.views;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.UiSupport;
import org.example.car_rental_management_system.UI.UiSupport.FilterOption;
import org.example.car_rental_management_system.UI.dialogs.VehicleDialog;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import org.example.car_rental_management_system.models.vehicles.VehicleType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

import java.util.List;

/** Fleet list. Everybody can see it; only administrators can change it. */
public class VehicleView extends AbstractCrudView<Vehicle> {
    private final TextField search = searchField("Search by plate, brand or model");
    private final ComboBox<FilterOption<VehicleType>> typeFilter = UiSupport.enumFilter("All types", VehicleType.values());
    private final ComboBox<FilterOption<VehicleStatus>> statusFilter =
            UiSupport.enumFilter("All statuses", VehicleStatus.values());

    public VehicleView(AppContext ctx, User user) {
        super(ctx, user);
        initialize();
    }

    @Override
    protected void configureColumns() {
        column("Plate", Vehicle::getPlateNumber, 80);
        column("Type", v -> v.getType().getLabel(), 90);
        column("Brand", Vehicle::getBrand, 100);
        column("Model", Vehicle::getModel, 110);
        column("Year", Vehicle::getProductionYear, 55);
        column("Specification", Vehicle::getSpecificationSummary, 190);
        column("Daily rate", v -> UiSupport.money(v.getDailyRate()), 85);
        column("Mileage", v -> v.getMileage() + " km", 85);
        column("Next service", v -> v.isServiceDue() ? "DUE (+" + (-v.getKmUntilService()) + " km)"
                : "in " + v.getKmUntilService() + " km", 120);
        column("Status", Vehicle::getStatus, 100);
    }

    @Override
    protected void configureFilters() {
        filterBar.getChildren().addAll(search, typeFilter, statusFilter);
        refreshOnChange(typeFilter, statusFilter);
    }

    @Override
    protected void configureActions() {
        if (user.canManageFleet()) {
            addButton("Add vehicle", this::add).getStyleClass().add("primary");
            addSelectionButton("Edit", this::edit);
            addSelectionButton("Delete", this::delete).getStyleClass().add("danger");
            onDoubleClick(this::edit);
        }
    }

    @Override
    protected List<Vehicle> loadData() {
        return ctx.getVehicleService().search(search.getText(), UiSupport.value(typeFilter), UiSupport.value(statusFilter));
    }

    @Override
    protected String rowStyleClass(Vehicle v) {
        if (v.getStatus() == VehicleStatus.RETIRED) {
            return "row-muted";
        }
        return v.isServiceDue() ? "row-warning" : null;
    }

    @Override
    protected boolean sameRow(Vehicle a, Vehicle b) {
        return a.getId() == b.getId();
    }

    private void add() {
        new VehicleDialog(window(), ctx.getVehicleService(), null).showAndWait().ifPresent(v -> refresh());
    }

    private void edit(Vehicle v) {
        new VehicleDialog(window(), ctx.getVehicleService(), v).showAndWait().ifPresent(saved -> refresh());
    }

    private void delete(Vehicle v) {
        if (UiSupport.confirm("Delete " + v.getDisplayName() + "?", "Maintenance and damage records of this vehicle "
                + "will be deleted too. This cannot be undone.")) {
            ctx.getVehicleService().delete(v.getId());
            refresh();
        }
    }
}
