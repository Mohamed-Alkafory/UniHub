package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.util.List;

/** Student/instructor chat: send a message to another account and read your own conversation. */
public final class MessagesController {

    private final AppNavigator nav;

    @FXML
    private ListView<String> messageList;
    @FXML
    private TextField recipientField;
    @FXML
    private TextArea textArea;
    @FXML
    private Button sendButton;
    @FXML
    private Button reloadButton;
    @FXML
    private ProgressIndicator progress;
    @FXML
    private Label statusLabel;

    public MessagesController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        setBusy(false);
        Platform.runLater(this::reload);
    }

    @FXML
    private void onReload() {
        reload();
    }

    @FXML
    private void onSend() {
        Integer recipient = parse(recipientField.getText());
        String body = textArea.getText() == null ? "" : textArea.getText().trim();
        if (recipient == null) {
            showStatus("Enter the recipient's numeric user id.", true);
            return;
        }
        if (body.isEmpty()) {
            showStatus("Type a message first.", true);
            return;
        }
        setBusy(true);
        nav.api().sendMessage(recipient, body, response -> {
            setBusy(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Cannot send the message", response);
                return;
            }
            textArea.clear();
            showStatus(Responses.message(response), false);
            reload();
        }, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void reload() {
        setBusy(true);
        nav.api().getMessages(response -> {
            setBusy(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Cannot load the messages", response);
                return;
            }
            List<String> items = Responses.list(response, ProtocolKeys.MESSAGES, String.class);
            messageList.setItems(FXCollections.observableArrayList(items));
            showStatus(items.size() + " message(s).", false);
        }, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        sendButton.setDisable(busy);
        reloadButton.setDisable(busy);
    }

    private void showStatus(String message, boolean error) {
        statusLabel.setText(message == null ? "" : message);
        statusLabel.getStyleClass().removeAll("status-info", "status-error");
        statusLabel.getStyleClass().add(error ? "status-error" : "status-info");
    }

    private static Integer parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(raw.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
