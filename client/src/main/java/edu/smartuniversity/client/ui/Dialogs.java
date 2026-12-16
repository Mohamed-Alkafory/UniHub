package edu.smartuniversity.client.ui;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.shared.responses.Response;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

import java.util.Optional;

/** One place for every message the user sees, so error text stays consistent. */
public final class Dialogs {

    private Dialogs() {
    }

    public static void info(Window owner, String header, String content) {
        show(owner, Alert.AlertType.INFORMATION, "UniHub", header, content);
    }

    public static void error(Window owner, String header, String content) {
        show(owner, Alert.AlertType.ERROR, "UniHub", header, content);
    }

    public static boolean confirm(Window owner, String header, String content) {
        Alert alert = build(owner, Alert.AlertType.CONFIRMATION, "Please confirm", header, content);
        alert.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == ButtonType.OK;
    }

    /** Shows the server's own message plus the error code, which is what the team debugs with. */
    public static void failed(Window owner, String header, Response response) {
        String code = Responses.errorCode(response);
        String content = Responses.message(response);
        if (code != null && !code.isBlank()) {
            content = content + "\n\nError code: " + code;
        }
        error(owner, header, content);
    }

    public static void networkFailed(Window owner, Throwable error) {
        String detail = error == null || error.getMessage() == null ? "no details" : error.getMessage();
        error(owner, "Cannot reach the server",
                "The client could not talk to the server.\n\n" + detail
                        + "\n\nCheck that the server is running and that the host and port in "
                        + "client.properties are correct.");
    }

    private static void show(Window owner, Alert.AlertType type, String title, String header, String content) {
        build(owner, type, title, header, content).showAndWait();
    }

    private static Alert build(Window owner, Alert.AlertType type, String title, String header, String content) {
        Alert alert = new Alert(type);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.getDialogPane().setMinWidth(440);
        return alert;
    }
}
