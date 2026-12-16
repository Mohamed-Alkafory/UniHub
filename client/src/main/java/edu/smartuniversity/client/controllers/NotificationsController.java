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

import java.util.List;

/** The newest notifications for the signed-in account. */
public final class NotificationsController {

    private final AppNavigator nav;

    @FXML
    private ListView<String> notificationList;
    @FXML
    private Button reloadButton;
    @FXML
    private ProgressIndicator progress;
    @FXML
    private Label statusLabel;

    public NotificationsController(AppNavigator nav) {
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

    private void reload() {
        setBusy(true);
        nav.api().getNotifications(response -> {
            setBusy(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Cannot load the notifications", response);
                return;
            }
            List<String> items = Responses.list(response, ProtocolKeys.NOTIFICATIONS, String.class);
            notificationList.setItems(FXCollections.observableArrayList(items));
            statusLabel.setText(items.isEmpty() ? "Nothing yet." : items.size() + " notification(s).");
        }, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        reloadButton.setDisable(busy);
    }
}
