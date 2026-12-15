package edu.smartuniversity.client.util;

import edu.smartuniversity.client.ClientApp;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;

public final class SceneNavigator {

    private static final String VIEWS = "/edu/smartuniversity/client/views/";
    private static final String STYLES = "/edu/smartuniversity/client/styles.css";

    private SceneNavigator() {
    }

    public static void goTo(Stage stage, String fxml) throws IOException {
        FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                SceneNavigator.class.getResource(VIEWS + fxml), fxml + " not found"));
        Parent root = loader.load();
        Scene scene = new Scene(root);
        var styles = ClientApp.class.getResource(STYLES);
        if (styles != null && !scene.getStylesheets().contains(styles.toExternalForm())) {
            scene.getStylesheets().add(styles.toExternalForm());
        }
        stage.setScene(scene);
    }
}
