package org.example.car_rental_management_system.UI;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.views.CustomerView;
import org.example.car_rental_management_system.UI.views.DamageView;
import org.example.car_rental_management_system.UI.views.MaintenanceView;
import org.example.car_rental_management_system.UI.views.MyRentalsView;
import org.example.car_rental_management_system.UI.views.RentalView;
import org.example.car_rental_management_system.UI.views.ReportView;
import org.example.car_rental_management_system.UI.views.UserView;
import org.example.car_rental_management_system.UI.views.VehicleView;
import org.example.car_rental_management_system.interfaces.RentalEventListener;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

/**
 * Main window. The set of tabs depends on what the logged-in user object allows,
 * so every role gets its own screens without any role-name checks in the UI.
 */
public class MainWindow {
    private final AppContext ctx;
    private final User user;
    private final Stage stage;
    private final Runnable onLogout;
    private final TabPane tabs = new TabPane();
    private final Label statusLabel = new Label();
    private final RentalEventListener alertListener;

    public MainWindow(AppContext ctx, User user, Stage stage, Runnable onLogout) {
        this.ctx = ctx;
        this.user = user;
        this.stage = stage;
        this.onLogout = onLogout;
        this.alertListener = new RentalEventListener() {
            @Override
            public void onServiceDue(Vehicle vehicle) {
                Platform.runLater(() -> UiSupport.info("Service due", vehicle.getDisplayName() + " has driven "
                        + vehicle.getKmSinceLastService() + " km since its last service (interval "
                        + vehicle.getServiceIntervalKm() + " km). Please schedule maintenance."));
            }
        };
    }

    public Scene buildScene() {
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        addTab("Vehicles", new VehicleView(ctx, user));
        if (user.canViewOwnRentals()) {
            addTab("My rentals", new MyRentalsView(ctx, user));
        }
        if (user.canManageCustomers()) {
            addTab("Customers", new CustomerView(ctx, user));
        }
        if (user.canManageRentals()) {
            addTab("Rentals", new RentalView(ctx, user));
        }
        if (user.canManageMaintenance()) {
            addTab("Maintenance", new MaintenanceView(ctx, user));
        }
        if (user.canManageDamages()) {
            addTab("Damages", new DamageView(ctx, user));
        }
        if (user.canViewReports()) {
            addTab("Reports", new ReportView(ctx));
        }
        if (user.canManageUsers()) {
            addTab("Users", new UserView(ctx, user));
        }
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, old, tab) -> {
            if (tab != null && tab.getContent() instanceof Refreshable view) {
                view.refresh();
            }
            updateStatusBar();
        });

        BorderPane root = new BorderPane(tabs);
        root.setTop(buildHeader());
        HBox statusBar = new HBox(statusLabel);
        statusBar.getStyleClass().add("status-bar");
        root.setBottom(statusBar);
        updateStatusBar();

        Scene scene = new Scene(root, 1280, 760);
        if (UiSupport.STYLESHEET != null) {
            scene.getStylesheets().add(UiSupport.STYLESHEET);
        }
        return scene;
    }

    public void show() {
        ctx.getEvents().subscribe(alertListener);
        stage.setTitle("Car Rental Management System - " + user.getFullName());
        stage.setScene(buildScene());
        stage.setMinWidth(1000);
        stage.setMinHeight(600);
        stage.show();
    }

    private Node buildHeader() {
        Label title = new Label("Car Rental Management System");
        title.getStyleClass().add("app-title");
        Label who = new Label(user.getFullName() + "  |  " + user.getRole().getLabel());
        who.setTooltip(new javafx.scene.control.Tooltip(user.describeAccess()));
        who.getStyleClass().add("app-user");
        Button logout = new Button("Log out");
        logout.setOnAction(e -> logout());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(16, title, spacer, who, logout);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("app-header");
        return header;
    }

    private void addTab(String title, Node content) {
        tabs.getTabs().add(new Tab(title, content));
    }

    private void updateStatusBar() {
        if (!user.getRole().isStaff()) {
            statusLabel.setText("Your access: " + user.describeAccess());
            return;
        }
        UiSupport.run(() -> {
            long available = ctx.getVehicleService().findAll().stream().filter(Vehicle::isAvailable).count();
            long rented = ctx.getVehicleService().findAll().stream()
                    .filter(v -> v.getStatus() == VehicleStatus.RENTED).count();
            int overdue = ctx.getRentalService().findOverdue().size();
            int serviceDue = ctx.getVehicleService().findServiceDue().size();
            statusLabel.setText(String.format("Available vehicles: %d   |   Rented: %d   |   Overdue rentals: %d   |   "
                    + "Vehicles due for service: %d", available, rented, overdue, serviceDue));
        });
    }

    private void logout() {
        ctx.getEvents().unsubscribe(alertListener);
        onLogout.run();
    }
}
