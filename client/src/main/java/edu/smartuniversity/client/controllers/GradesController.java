package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import edu.smartuniversity.client.ui.Format;
import edu.smartuniversity.client.ui.Tables;
import edu.smartuniversity.shared.models.GradeRecord;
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

/** Academic results: every grade the student has, with remarks. */
public final class GradesController {

    private final AppNavigator nav;
    private final ObservableList<GradeRecord> grades = FXCollections.observableArrayList();

    @FXML
    private TableView<GradeRecord> gradesTable;

    @FXML
    private Button refreshButton;

    @FXML
    private ProgressIndicator progress;

    @FXML
    private Label summaryLabel;

    public GradesController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Tables.columns(gradesTable,
                Tables.column("Course ID", 90, record -> String.valueOf(record.courseId())),
                Tables.column("Course", 280, record -> Format.text(record.courseName())),
                Tables.column("Grade", 90, record -> Format.text(record.grade())),
                Tables.column("Remarks", 320, record -> Format.text(record.remarks())));
        gradesTable.setItems(grades);
        gradesTable.setPlaceholder(new Label("No grades recorded yet."));
        setBusy(false);
        Platform.runLater(this::reload);
    }

    @FXML
    private void onRefresh() {
        reload();
    }

    private void reload() {
        setBusy(true);
        nav.api().viewGrades(this::onGrades, this::onNetworkError);
    }

    private void onGrades(Response response) {
        setBusy(false);
        if (!response.success()) {
            Dialogs.failed(nav.window(), "Cannot load your grades", response);
            return;
        }
        List<GradeRecord> loaded = Responses.list(response, ProtocolKeys.GRADE_RECORDS, GradeRecord.class);
        grades.setAll(loaded);
        long graded = loaded.stream().filter(record -> record.grade() != null && !record.grade().isBlank()).count();
        summaryLabel.setText(graded + " of " + loaded.size() + " courses have a grade.");
        nav.setStatus(Responses.message(response));
    }

    private void onNetworkError(Throwable error) {
        setBusy(false);
        Dialogs.networkFailed(nav.window(), error);
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        refreshButton.setDisable(busy);
    }
}
