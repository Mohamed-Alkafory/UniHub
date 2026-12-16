package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;

/** Change the signed-in account's own password. */
public final class ChangePasswordController {

    private final AppNavigator nav;

    @FXML
    private PasswordField oldPasswordField;
    @FXML
    private PasswordField newPasswordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private Button saveButton;
    @FXML
    private ProgressIndicator progress;
    @FXML
    private Label statusLabel;

    public ChangePasswordController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        setBusy(false);
        showStatus("", false);
    }

    @FXML
    private void onChange() {
        String oldPassword = oldPasswordField.getText() == null ? "" : oldPasswordField.getText();
        String newPassword = newPasswordField.getText() == null ? "" : newPasswordField.getText();
        String confirm = confirmPasswordField.getText() == null ? "" : confirmPasswordField.getText();

        if (oldPassword.isBlank()) {
            showStatus("Enter your current password.", true);
            return;
        }
        if (newPassword.length() < 6) {
            showStatus("The new password needs at least 6 characters.", true);
            return;
        }
        if (!newPassword.equals(confirm)) {
            showStatus("The two new passwords do not match.", true);
            return;
        }

        setBusy(true);
        nav.api().changePassword(oldPassword, newPassword, response -> {
            setBusy(false);
            if (!response.success()) {
                showStatus(Responses.message(response), true);
                return;
            }
            oldPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
            showStatus(Responses.message(response), false);
            nav.setStatus("Password changed.");
        }, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        saveButton.setDisable(busy);
    }

    private void showStatus(String message, boolean error) {
        statusLabel.setText(message == null ? "" : message);
        statusLabel.getStyleClass().removeAll("status-info", "status-error");
        statusLabel.getStyleClass().add(error ? "status-error" : "status-info");
    }
}
