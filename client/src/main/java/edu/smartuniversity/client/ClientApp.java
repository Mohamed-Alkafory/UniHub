package edu.smartuniversity.client;

import edu.smartuniversity.client.network.ClientNetwork;
import edu.smartuniversity.client.ui.AppNavigator;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * JavaFX entry point. Opens the login screen; every other screen is FXML under
 * {@code src/main/resources/edu/smartuniversity/client/views} and is swapped in by
 * {@link AppNavigator}.
 *
 * <p>The client talks to the server only through {@link ClientNetwork}; it never imports server
 * classes or the JDBC driver.</p>
 */
public class ClientApp extends Application {

    @Override
    public void start(Stage stage) {
        new AppNavigator(stage).start();
    }

    @Override
    public void stop() {
        ClientNetwork.getInstance().close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
