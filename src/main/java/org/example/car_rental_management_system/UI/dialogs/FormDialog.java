package org.example.car_rental_management_system.UI.dialogs;

import org.example.car_rental_management_system.UI.UiSupport;
import org.example.car_rental_management_system.exceptions.ValidationException;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Base class of all data-entry dialogs. When the user presses OK, {@link #submit()} is called;
 * if it throws a validation or business error, the message is shown inside the dialog and the dialog
 * stays open so the user can correct the input.
 *
 * @param <T> result of the dialog (usually the saved object)
 */
public abstract class FormDialog<T> extends Dialog<T> {
    protected final GridPane grid = new GridPane();
    private final Label errorLabel = new Label();
    private int row;
    private T result;

    /** A label + field pair that can be shown or hidden together. */
    protected record FormRow(Label label, Node field) {
        void setVisible(boolean visible) {
            label.setVisible(visible);
            label.setManaged(visible);
            field.setVisible(visible);
            field.setManaged(visible);
        }
    }

    protected FormDialog(Window owner, String title, String header) {
        if (owner != null) {
            initOwner(owner);
        }
        setTitle(title);
        setHeaderText(header);
        grid.setHgap(12);
        grid.setVgap(8);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(170);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setMinWidth(300);
        fields.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labels, fields);
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        errorLabel.setMaxWidth(480);
        getDialogPane().setContent(new VBox(10, grid, errorLabel));
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        UiSupport.style(this);

        Button ok = (Button) getDialogPane().lookupButton(ButtonType.OK);
        ok.setText("Save");
        ok.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                result = submit();
                errorLabel.setText("");
            } catch (RuntimeException e) {
                errorLabel.setText(UiSupport.userMessage(e));
                if (!UiSupport.isUserError(e)) {
                    UiSupport.showError(e);
                }
                event.consume(); // keep the dialog open
            }
        });
        setResultConverter(button -> button == ButtonType.OK ? result : null);
    }

    /** Validates the input, performs the operation and returns the result. */
    protected abstract T submit();

    protected void setOkText(String text) {
        ((Button) getDialogPane().lookupButton(ButtonType.OK)).setText(text);
    }

    protected FormRow addRow(String label, Node field) {
        Label l = new Label(label);
        grid.add(l, 0, row);
        grid.add(field, 1, row);
        if (field instanceof javafx.scene.control.Control control) {
            control.setMaxWidth(Double.MAX_VALUE);
        }
        row++;
        return new FormRow(l, field);
    }

    protected void addFullWidth(Node node) {
        grid.add(node, 0, row, 2, 1);
        row++;
    }

    protected void resize() {
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            getDialogPane().getScene().getWindow().sizeToScene();
        }
    }

    // ---------- parsing helpers with friendly messages ----------

    protected static TextField textField(String value, String prompt) {
        TextField field = new TextField(value == null ? "" : value);
        field.setPromptText(prompt);
        return field;
    }

    protected static int parseInt(TextField field, String name) {
        String text = field.getText() == null ? "" : field.getText().trim().replace(" ", "");
        if (text.isEmpty()) {
            throw new ValidationException(name + " is required.");
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new ValidationException(name + " must be a whole number.");
        }
    }

    protected static double parseDouble(TextField field, String name) {
        String text = field.getText() == null ? "" : field.getText().trim().replace(" ", "").replace(',', '.');
        if (text.isEmpty()) {
            throw new ValidationException(name + " is required.");
        }
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new ValidationException(name + " must be a number, e.g. 35.50.");
        }
    }

    protected static LocalDate date(DatePicker picker, String name) {
        // commit text typed into the editor without pressing Enter
        try {
            picker.setValue(picker.getConverter().fromString(picker.getEditor().getText()));
        } catch (RuntimeException e) {
            throw new ValidationException(name + " is not a valid date. Use the format yyyy-mm-dd.");
        }
        if (picker.getValue() == null) {
            throw new ValidationException(name + " is required.");
        }
        return picker.getValue();
    }

    protected static <V> V selected(ComboBox<V> combo, String name) {
        if (combo.getValue() == null) {
            throw new ValidationException("Select " + name.toLowerCase(Locale.ROOT) + ".");
        }
        return combo.getValue();
    }

    protected static DatePicker datePicker(LocalDate value) {
        return UiSupport.datePicker(value);
    }
}
