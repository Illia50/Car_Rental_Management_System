package org.example.car_rental_management_system.tools;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.MainWindow;
import org.example.car_rental_management_system.UI.dialogs.CustomerDialog;
import org.example.car_rental_management_system.UI.dialogs.DamageDialog;
import org.example.car_rental_management_system.UI.dialogs.LoginDialog;
import org.example.car_rental_management_system.UI.dialogs.MaintenanceDialog;
import org.example.car_rental_management_system.UI.dialogs.RentalDialog;
import org.example.car_rental_management_system.UI.dialogs.ReturnVehicleDialog;
import org.example.car_rental_management_system.UI.dialogs.UserDialog;
import org.example.car_rental_management_system.UI.dialogs.VehicleDialog;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.RentalFilter;
import org.example.car_rental_management_system.models.rentals.RentalStatus;
import org.example.car_rental_management_system.models.users.User;
import org.example.car_rental_management_system.models.vehicles.VehicleType;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Documentation helper (not a test): renders every screen of the application to PNG files
 * for the user manual. Run with the test class path; argument = output folder.
 */
public class ScreenshotTool {
    private static Path out;

    public static void main(String[] args) throws Exception {
        out = Path.of(args.length > 0 ? args[0] : "docs/screenshots");
        Files.createDirectories(out);
        Path db = Files.createTempDirectory("car-rental-shots").resolve("demo.db");
        System.setProperty(AppContext.DB_PATH_PROPERTY, db.toString());
        Platform.startup(() -> {
            try {
                capture();
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                Platform.exit();
            }
        });
    }

    private static void capture() throws Exception {
        AppContext ctx = AppContext.createDefault();
        ctx.initializeDatabase(true);
        User admin = ctx.getAuthService().login("Illia", "Odiichuk");
        User agent = ctx.getAuthService().login("Oksana", "Hrytsenko");
        User mechanic = ctx.getAuthService().login("Vasyl", "Petrenko");
        User customerUser = ctx.getAuthService().login("Andrii", "Kovalenko");

        LoginDialog login = new LoginDialog(ctx.getAuthService());
        ((TextField) login.getDialogPane().lookup(".text-field")).setText("Illia");
        dialog(login, "01_login");

        Scene main = new MainWindow(ctx, admin, new Stage(), () -> { }).buildScene();
        TabPane tabs = (TabPane) ((BorderPane) main.getRoot()).getCenter();
        String[] names = {"02_vehicles", "03_customers", "04_rentals", "05_maintenance", "06_damages", "07_reports_revenue",
                "09_users"};
        for (int i = 0; i < tabs.getTabs().size(); i++) {
            tabs.getSelectionModel().select(i);
            selectFirstRow(tabs.getTabs().get(i).getContent());
            scene(main, names[i]);
        }
        tabs.getSelectionModel().select(5);
        Node reports = tabs.getTabs().get(5).getContent();
        @SuppressWarnings("unchecked")
        ComboBox<String> reportType = (ComboBox<String>) reports.lookup(".combo-box");
        reportType.getSelectionModel().select(1);
        scene(main, "08_reports_fleet");

        scene(new MainWindow(ctx, agent, new Stage(), () -> { }).buildScene(), "10_manager_main");
        Scene own = new MainWindow(ctx, customerUser, new Stage(), () -> { }).buildScene();
        ((TabPane) ((BorderPane) own.getRoot()).getCenter()).getSelectionModel().select(1);
        scene(own, "11_customer_main");
        scene(new MainWindow(ctx, mechanic, new Stage(), () -> { }).buildScene(), "19_mechanic_main");

        VehicleDialog vehicle = new VehicleDialog(null, ctx.getVehicleService(), null);
        @SuppressWarnings("unchecked")
        ComboBox<VehicleType> type = (ComboBox<VehicleType>) vehicle.getDialogPane().lookup(".combo-box");
        type.setValue(VehicleType.ELECTRIC_CAR);
        dialog(vehicle, "12_vehicle_dialog");

        CustomerDialog customer = new CustomerDialog(null, ctx.getCustomerService(), null);
        var fields = customer.getDialogPane().lookupAll(".text-field").stream()
                .filter(n -> n instanceof TextField && !(n.getParent() instanceof javafx.scene.control.DatePicker))
                .map(n -> (TextField) n).toList();
        fields.get(0).setText("Bohdan");
        fields.get(1).setText("Savchuk");
        fields.get(2).setText("bohdan.savchuk@");
        fields.get(3).setText("+370 612 00000");
        ((Button) customer.getDialogPane().lookupButton(ButtonType.OK)).fire();
        dialog(customer, "13_customer_validation");

        RentalDialog rental = new RentalDialog(null, ctx, agent, null);
        var combos = rental.getDialogPane().lookupAll(".combo-box").stream().map(n -> (ComboBox<?>) n).toList();
        combos.get(0).getSelectionModel().select(2);
        combos.get(1).getSelectionModel().select(9);
        dialog(rental, "14_rental_dialog");

        Rental active = ctx.getRentalService().search(new RentalFilter(null, RentalStatus.ACTIVE, null, null, false,
                java.time.LocalDate.now())).get(0);
        dialog(new ReturnVehicleDialog(null, ctx.getRentalService(), active,
                ctx.getVehicleService().findById(active.getVehicleId())), "15_return_dialog");
        dialog(new MaintenanceDialog(null, ctx, mechanic, null), "16_maintenance_dialog");
        dialog(new DamageDialog(null, ctx, null), "17_damage_dialog");
        UserDialog userDialog = new UserDialog(null, ctx.getUserService(), null);
        var userFields = userDialog.getDialogPane().lookupAll(".text-field").stream().map(n -> (TextField) n).toList();
        userFields.get(0).setText("Mykola");
        userFields.get(1).setText("Savchenko");
        dialog(userDialog, "18_user_dialog");
        System.out.println("Screenshots written to " + out.toAbsolutePath());
    }

    private static void selectFirstRow(Node content) {
        Node table = content.lookup(".table-view");
        if (table instanceof TableView<?> tv && !tv.getItems().isEmpty()) {
            tv.getSelectionModel().select(Math.min(1, tv.getItems().size() - 1));
        }
    }

    private static void scene(Scene scene, String name) throws Exception {
        Parent root = scene.getRoot();
        root.applyCss();
        root.layout();
        save(scene.snapshot(null), name);
    }

    private static void dialog(Dialog<?> dialog, String name) throws Exception {
        DialogPane pane = dialog.getDialogPane();
        pane.applyCss();
        pane.resize(Math.max(pane.prefWidth(-1), 520), pane.prefHeight(Math.max(pane.prefWidth(-1), 520)));
        pane.layout();
        save(pane.snapshot(null, null), name);
    }

    private static void save(WritableImage image, String name) throws Exception {
        int w = (int) image.getWidth();
        int h = (int) image.getHeight();
        BufferedImage buffered = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        PixelReader reader = image.getPixelReader();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                buffered.setRGB(x, y, reader.getArgb(x, y));
            }
        }
        ImageIO.write(buffered, "png", new File(out.toFile(), name + ".png"));
    }
}
