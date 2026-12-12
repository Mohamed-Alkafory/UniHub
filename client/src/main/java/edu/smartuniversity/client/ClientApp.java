package edu.smartuniversity.client;

import edu.smartuniversity.client.network.ClientNetwork;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;

/**
 * JavaFX entry point. Opens the login screen; all screens are FXML under
 * {@code src/main/resources/edu/smartuniversity/client/views}.
 *
 * <p>The client talks to the server only through {@link ClientNetwork}; it never imports server
 * classes or the JDBC driver.</p>
 */
public class ClientApp extends Application {

    private static final String VIEWS = "/edu/smartuniversity/client/views/";
    private static final String STYLES = "/edu/smartuniversity/client/styles.css";

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                ClientApp.class.getResource(VIEWS + "login.fxml"), "login.fxml not found"));
        Parent root = loader.load();

        Scene scene = new Scene(root);
        var styles = ClientApp.class.getResource(STYLES);
        if (styles != null) {
            scene.getStylesheets().add(styles.toExternalForm());
        }

        stage.setTitle("Smart University Management System");
        stage.setMinWidth(460);
        stage.setMinHeight(420);
        stage.setScene(scene);
        stage.show();

        // TODO(gui): keep a reference to the primary stage in a navigator and route to the
        // role-specific dashboard after a successful login.
    }

    @Override
    public void stop() {
        ClientNetwork.getInstance().close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
