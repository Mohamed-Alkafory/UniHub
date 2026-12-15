package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.network.ClientNetwork;
import edu.smartuniversity.client.network.NetworkException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.responses.Response;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller for the login screen.
 *
 * <p>Skeleton behaviour: validate that both fields are filled, send LOGIN asynchronously, and show
 * the server's reply. Role-based navigation and the dashboards are not implemented yet.</p>
 */
public final class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private Label statusLabel;

    @FXML
    private void initialize() {
        // TODO(gui): replace this with reusable validators and field-level error styling.
        Platform.runLater(usernameField::requestFocus);
    }

    @FXML
    private void onLogin() {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showStatus("Enter both username and password.", true);
            return;
        }

        setBusy(true);
        showStatus("Signing in...", false);

        // Never touches ClientNetwork#send on the FX thread: sendAsync dispatches to a worker and
        // calls these callbacks back on the FX thread.
        ClientNetwork.getInstance().login(username, password,
                response -> {
                    setBusy(false);
                    handleLoginResponse(response);
                },
                error -> {
                    setBusy(false);
                    // NetworkException messages are already written for the user.
                    showStatus(error instanceof NetworkException
                            ? error.getMessage()
                            : "Unexpected network error.", true);
                });
    }

    private void handleLoginResponse(Response response) {
        if (!response.success()) {
            showStatus(response.message(), true);
            return;
        }

        try {
            Object tokenObj = response.get(ProtocolKeys.SESSION_TOKEN);
            Object summaryObj = response.get(ProtocolKeys.USER_SUMMARY);
            String token = tokenObj != null ? tokenObj.toString() : null;
            if (token == null || token.isBlank()) {
                showStatus("Invalid login response (missing session).", true);
                return;
            }
            String username = "";
            String fullName = "";
            String role = "";
            if (summaryObj instanceof edu.smartuniversity.shared.models.UserSummary us) {
                username = us.username();
                fullName = us.fullName();
                role = us.role() != null ? us.role().name() : "";
            }
            edu.smartuniversity.client.session.Session.getInstance().set(token, username, fullName, role);
            javafx.stage.Stage stage = (javafx.stage.Stage) loginButton.getScene().getWindow();
            edu.smartuniversity.client.util.SceneNavigator.goTo(stage, "courses.fxml");
        } catch (Exception e) {
            showStatus("Login OK, but failed to open next screen: " + e.getMessage(), true);
        }
    }

    private void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        usernameField.setDisable(busy);
        passwordField.setDisable(busy);
    }

    private void showStatus(String message, boolean error) {
        statusLabel.setText(message == null ? "" : message);
        statusLabel.getStyleClass().removeAll("status-error", "status-info");
        statusLabel.getStyleClass().add(error ? "status-error" : "status-info");
    }
}
