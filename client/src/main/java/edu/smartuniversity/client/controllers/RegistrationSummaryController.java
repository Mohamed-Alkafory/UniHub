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
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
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
    private Button exportButton;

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

    /**
     * Optional advanced feature: saves the same report as a CSV file the administrator can open in
     * Excel or keep as a record.
     */
    @FXML
    private void onExport() {
        setBusy(true);
        nav.api().exportRegistrationReport(this::onReport, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void onReport(Response response) {
        setBusy(false);
        if (!response.success()) {
            Dialogs.failed(nav.window(), "Cannot export the report", response);
            return;
        }
        String csv = String.valueOf(response.get(ProtocolKeys.REPORT));
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save the registration report");
        chooser.setInitialFileName("registration-report.csv");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV file", "*.csv"));
        File target = chooser.showSaveDialog(nav.window());
        if (target == null) {
            nav.setStatus("Export cancelled.");
            return;
        }
        try {
            Files.writeString(target.toPath(), csv);
            Dialogs.info(nav.window(), "Report exported",
                    "Saved to " + target.getAbsolutePath());
        } catch (IOException e) {
            Dialogs.error(nav.window(), "Cannot save the file", e.getMessage());
        }
        nav.setStatus(Responses.message(response));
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
        exportButton.setDisable(busy);
    }
}
