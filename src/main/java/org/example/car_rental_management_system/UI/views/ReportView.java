package org.example.car_rental_management_system.UI.views;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.Refreshable;
import org.example.car_rental_management_system.UI.UiSupport;
import org.example.car_rental_management_system.models.reports.FleetReportRow;
import org.example.car_rental_management_system.models.reports.RevenueReportRow;
import org.example.car_rental_management_system.util.Money;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

/**
 * Reports: revenue by vehicle type (table + chart) and fleet performance per vehicle; both exportable to CSV.
 */
public class ReportView extends BorderPane implements Refreshable {
    private static final String REVENUE = "Revenue by vehicle type";
    private static final String FLEET = "Fleet performance (per vehicle)";

    private final AppContext ctx;
    private final ComboBox<String> reportType = new ComboBox<>();
    private final DatePicker from = UiSupport.datePicker(LocalDate.now().minusMonths(3).withDayOfMonth(1));
    private final DatePicker to = UiSupport.datePicker(LocalDate.now());
    private final TableView<RevenueReportRow> revenueTable = new TableView<>();
    private final TableView<FleetReportRow> fleetTable = new TableView<>();
    private final BarChart<String, Number> chart = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private final Label totals = new Label();

    public ReportView(AppContext ctx) {
        this.ctx = ctx;
        getStyleClass().add("crud-view");
        reportType.getItems().setAll(REVENUE, FLEET);
        reportType.setValue(REVENUE);

        Button generate = new Button("Generate");
        generate.getStyleClass().add("primary");
        generate.setOnAction(e -> refresh());
        Button export = new Button("Export to CSV...");
        export.setOnAction(e -> UiSupport.run(this::export));
        HBox filters = new HBox(8, new Label("Report"), reportType, new Label("Returned from"), from, new Label("to"), to,
                generate, export);
        filters.getStyleClass().add("toolbar");
        filters.setAlignment(Pos.CENTER_LEFT);
        setTop(filters);

        configureRevenueTable();
        configureFleetTable();
        chart.setTitle("Total revenue by vehicle type, EUR");
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setPrefHeight(260);
        revenueTable.setPrefHeight(200);
        reportType.valueProperty().addListener((o, a, b) -> refresh());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bottom = new HBox(spacer, totals);
        bottom.getStyleClass().add("toolbar");
        totals.getStyleClass().add("report-total");
        setBottom(bottom);
        refresh();
    }

    @Override
    public void refresh() {
        UiSupport.run(() -> {
            if (REVENUE.equals(reportType.getValue())) {
                List<RevenueReportRow> rows = ctx.getReportService().revenueByVehicleType(from.getValue(), to.getValue());
                revenueTable.getItems().setAll(rows);
                XYChart.Series<String, Number> series = new XYChart.Series<>();
                rows.forEach(r -> series.getData().add(new XYChart.Data<>(r.vehicleType(), r.totalRevenue())));
                chart.getData().setAll(List.of(series));
                VBox box = new VBox(10, revenueTable, chart);
                box.setPadding(Insets.EMPTY);
                VBox.setVgrow(revenueTable, Priority.ALWAYS);
                setCenter(box);
                totals.setText(String.format("Rentals: %d   |   Rental days: %d   |   Total revenue: %s",
                        rows.stream().mapToInt(RevenueReportRow::rentals).sum(),
                        rows.stream().mapToLong(RevenueReportRow::rentalDays).sum(),
                        Money.format(rows.stream().mapToDouble(RevenueReportRow::totalRevenue).sum())));
            } else {
                List<FleetReportRow> rows = ctx.getReportService().fleetPerformance(from.getValue(), to.getValue());
                fleetTable.getItems().setAll(rows);
                BorderPane.setMargin(fleetTable, Insets.EMPTY);
                setCenter(fleetTable);
                totals.setText(String.format("Revenue: %s   |   Maintenance: %s   |   Damage: %s   |   Net: %s",
                        Money.format(rows.stream().mapToDouble(FleetReportRow::revenue).sum()),
                        Money.format(rows.stream().mapToDouble(FleetReportRow::maintenanceCost).sum()),
                        Money.format(rows.stream().mapToDouble(FleetReportRow::damageCost).sum()),
                        Money.format(rows.stream().mapToDouble(FleetReportRow::net).sum())));
            }
        });
    }

    private void export() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save report");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV file", "*.csv"));
        boolean revenue = REVENUE.equals(reportType.getValue());
        chooser.setInitialFileName((revenue ? "revenue_report_" : "fleet_report_") + from.getValue() + "_" + to.getValue()
                + ".csv");
        File file = chooser.showSaveDialog(getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            if (revenue) {
                ctx.getReportService().exportRevenue(revenueTable.getItems(), file.toPath());
            } else {
                ctx.getReportService().exportFleet(fleetTable.getItems(), file.toPath());
            }
            UiSupport.info("Report exported", file.getAbsolutePath());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + file, e);
        }
    }

    private void configureRevenueTable() {
        revenueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        revenueTable.setPlaceholder(new Label("No completed rentals in the selected period."));
        add(revenueTable, "Vehicle type", RevenueReportRow::vehicleType);
        add(revenueTable, "Rentals", RevenueReportRow::rentals);
        add(revenueTable, "Rental days", RevenueReportRow::rentalDays);
        add(revenueTable, "Rental revenue", r -> Money.format(r.rentalRevenue()));
        add(revenueTable, "Extra charges", r -> Money.format(r.extraCharges()));
        add(revenueTable, "Total revenue", r -> Money.format(r.totalRevenue()));
    }

    private void configureFleetTable() {
        fleetTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        fleetTable.setPlaceholder(new Label("No vehicles."));
        add(fleetTable, "Plate", FleetReportRow::plateNumber);
        add(fleetTable, "Vehicle", FleetReportRow::vehicle);
        add(fleetTable, "Type", FleetReportRow::vehicleType);
        add(fleetTable, "Rentals", FleetReportRow::rentals);
        add(fleetTable, "Days rented", FleetReportRow::daysRented);
        add(fleetTable, "Revenue", r -> Money.format(r.revenue()));
        add(fleetTable, "Maintenance", r -> Money.format(r.maintenanceCost()));
        add(fleetTable, "Damage (company)", r -> Money.format(r.damageCost()));
        add(fleetTable, "Net result", r -> Money.format(r.net()));
    }

    private static <T, V> void add(TableView<T> table, String title, Function<T, V> getter) {
        TableColumn<T, V> column = new TableColumn<>(title);
        column.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(getter.apply(cd.getValue())));
        table.getColumns().add(column);
    }
}
