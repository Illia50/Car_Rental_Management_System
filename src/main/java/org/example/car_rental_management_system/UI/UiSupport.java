package org.example.car_rental_management_system.UI;

import org.example.car_rental_management_system.exceptions.AuthenticationException;
import org.example.car_rental_management_system.exceptions.BusinessRuleException;
import org.example.car_rental_management_system.exceptions.ConstraintViolationException;
import org.example.car_rental_management_system.exceptions.DataAccessException;
import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.util.Money;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.util.converter.LocalDateStringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shared UI helpers: one place that turns exceptions into user messages, standard alerts,
 * and "All / value" filter combo boxes.
 */
public final class UiSupport {
    private static final Logger LOG = Logger.getLogger(UiSupport.class.getName());
    public static final String STYLESHEET = UiSupport.class.getResource("/styles.css") == null
            ? null : UiSupport.class.getResource("/styles.css").toExternalForm();

    static {
        // Pacifico (SIL Open Font License) is used only for the application name, see styles.css
        try (var in = UiSupport.class.getResourceAsStream("/fonts/Pacifico-Regular.ttf")) {
            if (in == null || javafx.scene.text.Font.loadFont(in, 22) == null) {
                LOG.warning("Pacifico font could not be loaded, the default font is used instead");
            }
        } catch (java.io.IOException e) {
            LOG.warning("Pacifico font could not be loaded: " + e.getMessage());
        }
    }

    private UiSupport() {
    }

    /** Item of a filter combo box; value null means "no filter". */
    public record FilterOption<T>(String label, T value) {
        @Override
        public String toString() {
            return label;
        }
    }

    /** Runs a UI action and shows any error to the user instead of letting it crash the application. */
    public static void run(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    public static void showError(RuntimeException e) {
        if (isUserError(e)) {
            warn(e.getMessage());
        } else {
            LOG.log(Level.SEVERE, "Unexpected error", e);
            error("Something went wrong", userMessage(e));
        }
    }

    /** Errors caused by input or business rules are expected and are not logged as failures. */
    public static boolean isUserError(RuntimeException e) {
        return e instanceof ValidationException || e instanceof BusinessRuleException
                || e instanceof AuthenticationException;
    }

    public static String userMessage(RuntimeException e) {
        if (isUserError(e)) {
            return e.getMessage();
        }
        if (e instanceof ConstraintViolationException) {
            return "The database rejected the change because it conflicts with existing data.\n" + e.getMessage();
        }
        if (e instanceof DataAccessException) {
            return "Database error. Please try again.\nDetails: " + e.getMessage();
        }
        return "Unexpected error: " + e + "\nDetails were written to logs/car_rental0.log.";
    }

    public static void info(String header, String message) {
        show(Alert.AlertType.INFORMATION, "Information", header, message);
    }

    public static void warn(String message) {
        show(Alert.AlertType.WARNING, "Cannot continue", null, message);
    }

    public static void error(String header, String message) {
        show(Alert.AlertType.ERROR, "Error", header, message);
    }

    public static boolean confirm(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.setTitle("Please confirm");
        alert.setHeaderText(header);
        style(alert);
        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == ButtonType.YES;
    }

    private static void show(Alert.AlertType type, String title, String header, String message) {
        Alert alert = new Alert(type, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.getDialogPane().setMinWidth(420);
        style(alert);
        alert.showAndWait();
    }

    public static void style(Dialog<?> dialog) {
        if (STYLESHEET != null) {
            dialog.getDialogPane().getStylesheets().add(STYLESHEET);
        }
    }

    public static <E extends Enum<E>> ComboBox<FilterOption<E>> enumFilter(String allLabel, E[] values) {
        List<FilterOption<E>> options = new ArrayList<>();
        options.add(new FilterOption<>(allLabel, null));
        for (E value : values) {
            options.add(new FilterOption<>(value.toString(), value));
        }
        return filterCombo(options);
    }

    public static ComboBox<FilterOption<Boolean>> booleanFilter(String allLabel, String trueLabel, String falseLabel) {
        return filterCombo(List.of(new FilterOption<>(allLabel, null), new FilterOption<>(trueLabel, true),
                new FilterOption<>(falseLabel, false)));
    }

    private static <T> ComboBox<FilterOption<T>> filterCombo(List<FilterOption<T>> options) {
        ComboBox<FilterOption<T>> combo = new ComboBox<>();
        combo.getItems().setAll(options);
        combo.getSelectionModel().selectFirst();
        return combo;
    }

    public static <T> T value(ComboBox<FilterOption<T>> combo) {
        FilterOption<T> selected = combo.getValue();
        return selected == null ? null : selected.value();
    }

    /** Date picker that always uses the ISO format yyyy-mm-dd, independent of the computer's locale. */
    public static DatePicker datePicker(LocalDate value) {
        DatePicker picker = new DatePicker(value);
        picker.setConverter(new LocalDateStringConverter(DateTimeFormatter.ISO_LOCAL_DATE, DateTimeFormatter.ISO_LOCAL_DATE));
        picker.setPromptText("yyyy-mm-dd");
        picker.setPrefWidth(140);
        return picker;
    }

    public static String date(LocalDate date) {
        return date == null ? "" : date.toString();
    }

    public static String money(Double amount) {
        return amount == null ? "" : Money.format(amount);
    }
}
