package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import edu.smartuniversity.client.ui.Format;
import edu.smartuniversity.client.ui.Tables;
import edu.smartuniversity.shared.models.RegistrationSummary;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.responses.Response;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableView;

import java.util.List;

/** Administrator report: seats taken and free for every course, with totals for the whole term. */
public final class RegistrationSummaryController {

    private final AppNavigator nav;
    private final ObservableList<RegistrationSummary> rows = FXCollections.observableArrayList();

    @FXML
    private TableView<RegistrationSummary> summaryTable;

    @FXML
    private Button refreshButton;

    @FXML
    private ProgressIndicator progress;

    @FXML
    private Label totalsLabel;

    public RegistrationSummaryController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Tables.columns(summaryTable,
                Tables.column("Course ID", 90, row -> String.valueOf(row.courseId())),
                Tables.column("Course", 240, row -> Format.text(row.courseName())),
                Tables.column("Instructor", 170, row -> Format.text(row.instructorName())),
                Tables.column("Capacity", 90, row -> String.valueOf(row.capacity())),
                Tables.column("Enrolled", 90, row -> String.valueOf(row.enrolledCount())),
                Tables.column("Free seats", 100, row -> String.valueOf(row.availableSeats())));
        summaryTable.setItems(rows);
        summaryTable.setPlaceholder(new Label("No courses to report yet."));
        setBusy(false);
        Platform.runLater(this::reload);
    }

    @FXML
    private void onRefresh() {
        reload();
    }

    private void reload() {
        setBusy(true);
        nav.api().getRegistrationSummary(this::onSummary, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void onSummary(Response response) {
        setBusy(false);
        if (!response.success()) {
            Dialogs.failed(nav.window(), "Cannot load the registration summary", response);
            return;
        }
        List<RegistrationSummary> loaded =
                Responses.list(response, ProtocolKeys.REGISTRATION_SUMMARIES, RegistrationSummary.class);
        rows.setAll(loaded);
        int capacity = loaded.stream().mapToInt(RegistrationSummary::capacity).sum();
        int enrolled = loaded.stream().mapToInt(RegistrationSummary::enrolledCount).sum();
        totalsLabel.setText(loaded.size() + " courses   ·   " + enrolled + " of " + capacity
                + " seats taken   ·   " + Math.max(0, capacity - enrolled) + " free");
        nav.setStatus(Responses.message(response));
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        refreshButton.setDisable(busy);
    }
}
