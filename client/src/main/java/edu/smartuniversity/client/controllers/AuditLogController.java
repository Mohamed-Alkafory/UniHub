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

/** Administrator only: the audit trail, newest entry first. */
public final class AuditLogController {

    private final AppNavigator nav;

    @FXML
    private ListView<String> entryList;
    @FXML
    private Button reloadButton;
    @FXML
    private ProgressIndicator progress;
    @FXML
    private Label statusLabel;

    public AuditLogController(AppNavigator nav) {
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
        nav.api().getAuditLog(response -> {
            setBusy(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Cannot load the audit log", response);
                return;
            }
            List<String> items = Responses.list(response, ProtocolKeys.AUDIT_ENTRIES, String.class);
            entryList.setItems(FXCollections.observableArrayList(items));
            statusLabel.setText(items.size() + " entries.");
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
