package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import edu.smartuniversity.client.ui.Format;
import edu.smartuniversity.client.ui.Validation;
import edu.smartuniversity.shared.models.Student;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.responses.Response;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;

/**
 * Student profile: the permitted fields are editable (name, email, department, academic year); the
 * account identity is read-only.
 */
public final class ProfileController {

    private final AppNavigator nav;

    @FXML
    private Label accountValue;

    @FXML
    private Label roleValue;

    @FXML
    private Label studentIdValue;

    @FXML
    private TextField fullNameField;

    @FXML
    private TextField emailField;

    @FXML
    private TextField departmentField;

    @FXML
    private TextField academicYearField;

    @FXML
    private Button saveButton;

    @FXML
    private Button reloadButton;

    @FXML
    private ProgressIndicator progress;

    @FXML
    private Label statusLabel;

    public ProfileController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        UserSummary user = nav.session().user();
        accountValue.setText(user == null ? "-" : Format.text(user.username()));
        roleValue.setText(user == null ? "-" : Format.role(user.role()));
        studentIdValue.setText(String.valueOf(nav.session().studentId()));
        setBusy(false);
        Platform.runLater(this::reload);
    }

    @FXML
    private void onReload() {
        reload();
    }

    @FXML
    private void onSave() {
        String fullName = text(fullNameField);
        String email = text(emailField);
        String department = text(departmentField);
        String academicYear = text(academicYearField);

        String problem = Validation.required(fullName, "Full name");
        if (problem == null) {
            problem = Validation.email(email);
        }
        if (problem == null) {
            problem = Validation.required(department, "Department");
        }
        if (problem == null) {
            problem = Validation.academicYear(academicYear);
        }
        if (problem != null) {
            statusLabel.setText(problem);
            statusLabel.getStyleClass().removeAll("status-info", "status-error");
            statusLabel.getStyleClass().add("status-error");
            return;
        }

        setBusy(true);
        nav.api().updateProfile(fullName, email, department, Integer.parseInt(academicYear), response -> {
            setBusy(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Cannot save your profile", response);
                return;
            }
            UserSummary updated = Responses.object(response, ProtocolKeys.USER_SUMMARY, UserSummary.class);
            nav.session().updateUser(updated);
            showStatus(Responses.message(response), false);
            nav.setStatus("Profile saved.");
            apply(updated, Responses.object(response, ProtocolKeys.STUDENT, Student.class));
        }, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void reload() {
        setBusy(true);
        nav.api().getProfile(this::onProfile, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void onProfile(Response response) {
        setBusy(false);
        if (!response.success()) {
            Dialogs.failed(nav.window(), "Cannot load your profile", response);
            return;
        }
        UserSummary user = Responses.object(response, ProtocolKeys.USER_SUMMARY, UserSummary.class);
        Student student = Responses.object(response, ProtocolKeys.STUDENT, Student.class);
        nav.session().updateUser(user);
        apply(user, student);
        showStatus("Profile loaded.", false);
        nav.setStatus(Responses.message(response));
    }

    private void apply(UserSummary user, Student student) {
        if (user != null) {
            accountValue.setText(Format.text(user.username()));
            roleValue.setText(Format.role(user.role()));
            fullNameField.setText(user.fullName() == null ? "" : user.fullName());
            emailField.setText(user.email() == null ? "" : user.email());
        }
        if (student != null) {
            studentIdValue.setText(String.valueOf(student.studentId()));
            departmentField.setText(student.department() == null ? "" : student.department());
            academicYearField.setText(String.valueOf(student.academicYear()));
        }
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        saveButton.setDisable(busy);
        reloadButton.setDisable(busy);
    }

    private void showStatus(String message, boolean error) {
        statusLabel.setText(message == null ? "" : message);
        statusLabel.getStyleClass().removeAll("status-info", "status-error");
        statusLabel.getStyleClass().add(error ? "status-error" : "status-info");
    }

    private static String text(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }
}
