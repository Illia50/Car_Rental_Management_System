package org.example.car_rental_management_system.UI.views;

import org.example.car_rental_management_system.AppContext;
import org.example.car_rental_management_system.UI.Refreshable;
import org.example.car_rental_management_system.UI.UiSupport;
import org.example.car_rental_management_system.models.users.User;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Window;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Template for every list screen: a filter bar on top, a table in the middle and action buttons below
 * (Template Method pattern). Subclasses only describe their columns, filters, actions and data source.
 *
 * @param <T> type of the rows
 */
public abstract class AbstractCrudView<T> extends BorderPane implements Refreshable {
    protected final AppContext ctx;
    protected final User user;
    protected final TableView<T> table = new TableView<>();
    protected final HBox filterBar = new HBox(8);
    protected final HBox actionBar = new HBox(8);
    private final Label countLabel = new Label();

    protected AbstractCrudView(AppContext ctx, User user) {
        this.ctx = ctx;
        this.user = user;
        getStyleClass().add("crud-view");
        filterBar.getStyleClass().add("toolbar");
        filterBar.setAlignment(Pos.CENTER_LEFT);
        actionBar.getStyleClass().add("toolbar");
        actionBar.setAlignment(Pos.CENTER_LEFT);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No records match the selected criteria."));
        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("row-warning", "row-muted");
                if (!empty && item != null) {
                    String styleClass = rowStyleClass(item);
                    if (styleClass != null) {
                        getStyleClass().add(styleClass);
                    }
                }
            }
        });
        setTop(filterBar);
        setCenter(table);
        setBottom(actionBar);
        BorderPane.setMargin(table, Insets.EMPTY);
    }

    /** Must be called at the end of the subclass constructor, when all its fields exist. */
    protected final void initialize() {
        configureColumns();
        configureFilters();
        configureActions();
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        actionBar.getChildren().addAll(spacer, countLabel);
        refresh();
    }

    protected abstract void configureColumns();

    protected abstract void configureFilters();

    protected abstract void configureActions();

    protected abstract List<T> loadData();

    /** Optional CSS class for a row ("row-warning" or "row-muted"). */
    protected String rowStyleClass(T item) {
        return null;
    }

    @Override
    public void refresh() {
        UiSupport.run(() -> {
            T selected = table.getSelectionModel().getSelectedItem();
            List<T> items = loadData();
            table.getItems().setAll(items);
            countLabel.setText(items.size() + " record(s)");
            if (selected != null) {
                table.getItems().stream().filter(i -> sameRow(i, selected)).findFirst()
                        .ifPresent(i -> table.getSelectionModel().select(i));
            }
        });
    }

    /** Used to keep the selection after refresh; subclasses compare ids. */
    protected boolean sameRow(T a, T b) {
        return a.equals(b);
    }

    // ---------- helpers for subclasses ----------

    protected <V> TableColumn<T, V> column(String title, Function<T, V> getter, double prefWidth) {
        TableColumn<T, V> column = new TableColumn<>(title);
        column.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(getter.apply(cd.getValue())));
        column.setPrefWidth(prefWidth);
        table.getColumns().add(column);
        return column;
    }

    protected TextField searchField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.setPrefWidth(260);
        field.textProperty().addListener((obs, old, text) -> refresh());
        return field;
    }

    protected void refreshOnChange(ComboBox<?>... combos) {
        for (ComboBox<?> combo : combos) {
            combo.valueProperty().addListener((obs, old, value) -> refresh());
        }
    }

    protected Button addButton(String text, Runnable action) {
        Button button = new Button(text);
        button.setOnAction(e -> UiSupport.run(action));
        actionBar.getChildren().add(button);
        return button;
    }

    /** Button that runs only when a row is selected and is disabled otherwise. */
    protected Button addSelectionButton(String text, Consumer<T> action) {
        Button button = addButton(text, () -> selected().ifPresentOrElse(action,
                () -> UiSupport.warn("Select a row in the table first.")));
        button.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        return button;
    }

    protected void onDoubleClick(Consumer<T> action) {
        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                selected().ifPresent(item -> UiSupport.run(() -> action.accept(item)));
            }
        });
    }

    protected Optional<T> selected() {
        return Optional.ofNullable(table.getSelectionModel().getSelectedItem());
    }

    protected Window window() {
        return getScene() == null ? null : getScene().getWindow();
    }
}
