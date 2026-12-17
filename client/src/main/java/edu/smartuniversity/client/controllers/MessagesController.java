package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.util.StringConverter;

import java.util.List;

/**
 * Student/instructor chat: pick a recipient from the people you may message, send, and read every
 * message this account sent or received.
 */
public final class MessagesController {

    private final AppNavigator nav;

    @FXML
    private ListView<String> messageList;
    @FXML
    private ComboBox<UserSummary> recipientBox;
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
        recipientBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(UserSummary user) {
                if (user == null) {
                    return "";
                }
                String name = user.fullName() == null || user.fullName().isBlank()
                        ? user.username() : user.fullName();
                return name + "  (" + user.username() + ")";
            }

            @Override
            public UserSummary fromString(String text) {
                return null;
            }
        });
        setBusy(false);
        Platform.runLater(() -> {
            loadContacts();
            reload();
        });
    }

    @FXML
    private void onReload() {
        loadContacts();
        reload();
    }

    @FXML
    private void onSend() {
        UserSummary recipient = recipientBox.getValue();
        String body = textArea.getText() == null ? "" : textArea.getText().trim();
        if (recipient == null) {
            showStatus("Choose who the message is for.", true);
            return;
        }
        if (body.isEmpty()) {
            showStatus("Type a message first.", true);
            return;
        }
        setBusy(true);
        nav.api().sendMessage(recipient.userId(), body, response -> {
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

    private void loadContacts() {
        nav.api().getChatContacts(response -> {
            if (!response.success()) {
                return;
            }
            List<UserSummary> contacts =
                    Responses.list(response, ProtocolKeys.CONTACTS, UserSummary.class);
            UserSummary selected = recipientBox.getValue();
            recipientBox.setItems(FXCollections.observableArrayList(contacts));
            if (selected != null) {
                for (UserSummary contact : contacts) {
                    if (contact.userId() == selected.userId()) {
                        recipientBox.setValue(contact);
                        return;
                    }
                }
            }
            if (!contacts.isEmpty()) {
                recipientBox.setValue(contacts.get(0));
            }
        }, error -> {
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
}
