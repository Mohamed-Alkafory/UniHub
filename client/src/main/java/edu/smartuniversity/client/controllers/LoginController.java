package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.network.NetworkException;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Validation;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.responses.Response;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;

/**
 * Login screen: validates both fields, sends LOGIN off the JavaFX thread and opens the dashboard
 * for the role the server reports.
 */
public final class LoginController {

    private final AppNavigator nav;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private ProgressIndicator progress;

    @FXML
    private Label statusLabel;

    public LoginController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        setBusy(false);
        usernameField.setOnAction(event -> passwordField.requestFocus());
        usernameField.textProperty().addListener((obs, old, value) -> clearError(usernameField));
        passwordField.textProperty().addListener((obs, old, value) -> clearError(passwordField));
        Platform.runLater(usernameField::requestFocus);
    }

    @FXML
    private void onLogin() {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();

        String problem = Validation.required(username, "Username");
        if (problem != null) {
            markError(usernameField);
            showStatus(problem, true);
            return;
        }
        problem = Validation.required(password, "Password");
        if (problem != null) {
            markError(passwordField);
            showStatus(problem, true);
            return;
        }

        setBusy(true);
        showStatus("Signing in...", false);
        nav.api().login(username, password, this::onResponse, this::onError);
    }

    private void onResponse(Response response) {
        setBusy(false);
        if (!response.success()) {
            showStatus(Responses.message(response), true);
            passwordField.clear();
            passwordField.requestFocus();
            return;
        }

        String token = Responses.string(response, ProtocolKeys.SESSION_TOKEN);
        UserSummary user = Responses.object(response, ProtocolKeys.USER_SUMMARY, UserSummary.class);
        if (token == null || user == null) {
            showStatus("The server accepted the login but sent no session token or account summary.",
                    true);
            return;
        }

        nav.session().signIn(token, user, response.data());
        nav.showWorkspace();
    }

    private void onError(Throwable error) {
        setBusy(false);
        if (error instanceof NetworkException) {
            // NetworkException messages are already written for the user.
            showStatus(error.getMessage(), true);
            return;
        }
        String detail = error == null || error.getMessage() == null ? "" : ": " + error.getMessage();
        showStatus("Cannot reach the server" + detail, true);
    }

    private void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        usernameField.setDisable(busy);
        passwordField.setDisable(busy);
        progress.setVisible(busy);
        progress.setManaged(busy);
    }

    private void showStatus(String message, boolean error) {
        statusLabel.setText(message == null ? "" : message);
        statusLabel.getStyleClass().removeAll("status-error", "status-info");
        statusLabel.getStyleClass().add(error ? "status-error" : "status-info");
    }

    private void markError(TextField field) {
        if (!field.getStyleClass().contains("field-error")) {
            field.getStyleClass().add("field-error");
        }
    }

    private void clearError(TextField field) {
        field.getStyleClass().remove("field-error");
    }
}
