package edu.smartuniversity.client.ui;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.function.Function;

/** Column helpers, so controllers stay short and every table looks the same. */
public final class Tables {

    private Tables() {
    }

    /** A text column that reads its value from the row. */
    public static <T> TableColumn<T, String> column(String title, double width, Function<T, String> value) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setSortable(true);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    /** Installs the given columns and switches off the "drag me around" default. */
    @SafeVarargs
    public static <T> void columns(TableView<T> table, TableColumn<T, ?>... columns) {
        table.getColumns().setAll(columns);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }
}
