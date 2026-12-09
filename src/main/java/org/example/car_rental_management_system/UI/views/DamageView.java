package org.example.car_rental_management_system.UI.views;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.UiSupport;
import org.example.car_rental_management_system.UI.UiSupport.FilterOption;
import org.example.car_rental_management_system.UI.dialogs.DamageDialog;
import org.example.car_rental_management_system.models.damages.DamageReport;
import org.example.car_rental_management_system.models.damages.DamageSeverity;
import org.example.car_rental_management_system.models.users.User;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

import java.util.List;

public class DamageView extends AbstractCrudView<DamageReport> {
    private final TextField search = searchField("Search by vehicle or description");
    private final ComboBox<FilterOption<DamageSeverity>> severityFilter =
            UiSupport.enumFilter("All severities", DamageSeverity.values());
    private final ComboBox<FilterOption<Boolean>> repairedFilter =
            UiSupport.booleanFilter("Repaired and open", "Repaired", "Not repaired");

    public DamageView(AppContext ctx, User user) {
        super(ctx, user);
        initialize();
    }

    @Override
    protected void configureColumns() {
        column("ID", DamageReport::getId, 45);
        column("Vehicle", DamageReport::getVehicleDisplayName, 210);
        column("Rental", d -> d.getRentalId() == null ? "" : "#" + d.getRentalId(), 60);
        column("Reported", d -> UiSupport.date(d.getReportedDate()), 90);
        column("Severity", DamageReport::getSeverity, 80);
        column("Description", DamageReport::getDescription, 240);
        column("Repair cost", d -> UiSupport.money(d.getRepairCost()), 95);
        column("Charged", d -> d.isChargedToCustomer() ? "Customer" : "Company", 80);
        column("Repaired", d -> d.isRepaired() ? "Yes" : "No", 70);
    }

    @Override
    protected void configureFilters() {
        filterBar.getChildren().addAll(search, severityFilter, repairedFilter);
        refreshOnChange(severityFilter, repairedFilter);
    }

    @Override
    protected void configureActions() {
        addButton("Report damage", this::add).getStyleClass().add("primary");
        addSelectionButton("Edit", this::edit);
        addSelectionButton("Mark repaired", this::markRepaired);
        addSelectionButton("Delete", this::delete).getStyleClass().add("danger");
        onDoubleClick(this::edit);
    }

    @Override
    protected List<DamageReport> loadData() {
        return ctx.getDamageService().search(search.getText(), UiSupport.value(severityFilter),
                UiSupport.value(repairedFilter));
    }

    @Override
    protected String rowStyleClass(DamageReport d) {
        if (d.isRepaired()) {
            return "row-muted";
        }
        return d.getSeverity().blocksRental() ? "row-warning" : null;
    }

    @Override
    protected boolean sameRow(DamageReport a, DamageReport b) {
        return a.getId() == b.getId();
    }

    private void add() {
        new DamageDialog(window(), ctx, null).showAndWait().ifPresent(d -> refresh());
    }

    private void edit(DamageReport d) {
        new DamageDialog(window(), ctx, d).showAndWait().ifPresent(saved -> refresh());
    }

    private void markRepaired(DamageReport d) {
        ctx.getDamageService().markRepaired(d.getId());
        refresh();
    }

    private void delete(DamageReport d) {
        if (UiSupport.confirm("Delete damage report #" + d.getId() + "?", d.getDescription())) {
            ctx.getDamageService().delete(d.getId());
            refresh();
        }
    }
}
