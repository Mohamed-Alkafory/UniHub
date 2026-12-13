package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import edu.smartuniversity.client.ui.Format;
import edu.smartuniversity.client.ui.Tables;
import edu.smartuniversity.client.ui.Validation;
import edu.smartuniversity.shared.models.EnrolledStudent;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.responses.Response;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

/**
 * Grade-entry screen: the class list of one course, plus the form that saves a grade for the
 * selected student.
 */
public final class ClassListController {

    private final AppNavigator nav;
    private final ObservableList<EnrolledStudent> students = FXCollections.observableArrayList();

    private int courseId;

    @FXML
    private Label titleLabel;

    @FXML
    private Label subtitleLabel;

    @FXML
    private TableView<EnrolledStudent> studentsTable;

    @FXML
    private TextField gradeField;

    @FXML
    private TextField remarksField;

    @FXML
    private Button saveButton;

    @FXML
    private Button refreshButton;

    @FXML
    private ProgressIndicator progress;

    @FXML
    private Label statusLabel;

    public ClassListController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Tables.columns(studentsTable,
                Tables.column("Student ID", 90, student -> String.valueOf(student.studentId())),
                Tables.column("Name", 200, student -> Format.text(student.fullName())),
                Tables.column("Department", 150, student -> Format.text(student.department())),
                Tables.column("Year", 60, student -> String.valueOf(student.academicYear())),
                Tables.column("Enrollment", 90, student -> String.valueOf(student.enrollmentId())),
                Tables.column("Status", 90, student -> Format.status(student.status())),
                Tables.column("Grade", 70, student -> Format.text(student.grade())),
                Tables.column("Remarks", 180, student -> Format.text(student.remarks())));
        studentsTable.setItems(students);
        studentsTable.setPlaceholder(new Label("Nobody is registered in this course yet."));
        studentsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected == null) {
                gradeField.clear();
                remarksField.clear();
                return;
            }
            gradeField.setText(selected.grade() == null ? "" : selected.grade());
            remarksField.setText(selected.remarks() == null ? "" : selected.remarks());
        });
        setBusy(false);
    }

    /** Loads the class list of one course; called by the navigator right after the screen opens. */
    public void open(int courseId, String courseName) {
        this.courseId = courseId;
        titleLabel.setText("Class list - " + Format.text(courseName));
        subtitleLabel.setText("Course #" + courseId + "   ·   pick a student, then save a grade.");
        reload();
    }

    @FXML
    private void onRefresh() {
        reload();
    }

    @FXML
    private void onSaveGrade() {
        EnrolledStudent selected = studentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(nav.window(), "Pick a student", "Select the student whose grade you are entering.");
            return;
        }
        String grade = gradeField.getText() == null ? "" : gradeField.getText().trim();
        String problem = Validation.grade(grade);
        if (problem != null) {
            showStatus(problem, true);
            return;
        }

        setBusy(true);
        nav.api().updateGrade(selected.enrollmentId(), grade,
                remarksField.getText() == null ? "" : remarksField.getText().trim(),
                response -> {
                    setBusy(false);
                    if (!response.success()) {
                        Dialogs.failed(nav.window(), "Cannot save the grade", response);
                        return;
                    }
                    showStatus(Responses.message(response), false);
                    nav.setStatus("Grade saved for " + Format.text(selected.fullName()) + ".");
                    reload();
                }, error -> {
                    setBusy(false);
                    Dialogs.networkFailed(nav.window(), error);
                });
    }

    @FXML
    private void onBack() {
        nav.showInstructorCourses();
    }

    private void reload() {
        setBusy(true);
        nav.api().getClassList(courseId, this::onClassList, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void onClassList(Response response) {
        setBusy(false);
        if (!response.success()) {
            Dialogs.failed(nav.window(), "Cannot load the class list", response);
            return;
        }
        List<EnrolledStudent> loaded = Responses.list(response, ProtocolKeys.ENROLLED_STUDENTS, EnrolledStudent.class);
        students.setAll(loaded);
        showStatus(loaded.size() == 1 ? "1 student enrolled." : loaded.size() + " students enrolled.", false);
        nav.setStatus(Responses.message(response));
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        saveButton.setDisable(busy);
        refreshButton.setDisable(busy);
    }

    private void showStatus(String message, boolean error) {
        statusLabel.setText(message == null ? "" : message);
        statusLabel.getStyleClass().removeAll("status-info", "status-error");
        statusLabel.getStyleClass().add(error ? "status-error" : "status-info");
    }
}
