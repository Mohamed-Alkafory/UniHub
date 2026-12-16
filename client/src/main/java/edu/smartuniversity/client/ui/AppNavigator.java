package edu.smartuniversity.client.ui;

import edu.smartuniversity.client.ClientApp;
import edu.smartuniversity.client.api.ApiClient;
import edu.smartuniversity.client.controllers.ClassListController;
import edu.smartuniversity.client.controllers.CourseDetailsController;
import edu.smartuniversity.client.controllers.CourseEnrollmentController;
import edu.smartuniversity.client.network.ClientNetwork;
import edu.smartuniversity.shared.models.Role;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;

/**
 * Owns the window, the signed-in {@link Session} and the {@link ApiClient}, and swaps the screens
 * inside one shell: a header with the account and a sign-out button, a role-aware navigation bar,
 * and a content area.
 *
 * <p>Every screen is an FXML file under {@code views/} with a controller that takes this navigator
 * as its only constructor argument, which is how a controller reaches the session and the API
 * without static state.</p>
 */
public final class AppNavigator {

    private static final String VIEWS = "/edu/smartuniversity/client/views/";
    private static final String STYLES = "/edu/smartuniversity/client/styles.css";

    private static final double WORKSPACE_WIDTH = 1140;
    private static final double WORKSPACE_HEIGHT = 760;

    private final Stage stage;
    private final Session session = new Session();
    private final ApiClient api = new ApiClient(ClientNetwork.getInstance(), session);

    private final StackPane content = new StackPane();
    private final Label statusLabel = new Label();
    private final Label userLabel = new Label();
    private final HBox navBar = new HBox(6);
    private Button activeNavButton;

    public AppNavigator(Stage stage) {
        this.stage = Objects.requireNonNull(stage, "stage");
    }

    // ------------------------------------------------------------------------ lifecycle

    public void start() {
        showLogin();
    }

    public void showLogin() {
        session.clear();
        Parent root = loadRoot("login.fxml");
        if (root == null) {
            return;
        }
        Scene scene = new Scene(root, 480, 540);
        applyStyles(scene);
        stage.setTitle("UniHub - Sign in");
        stage.setMinWidth(460);
        stage.setMinHeight(500);
        stage.setScene(scene);
        stage.show();
        stage.setWidth(480);
        stage.setHeight(540);
    }

    /** Builds the signed-in shell and opens the role's dashboard. */
    public void showWorkspace() {
        if (!session.isSignedIn()) {
            showLogin();
            return;
        }

        Label brand = new Label("UniHub");
        brand.getStyleClass().add("brand");
        Label subtitle = new Label(Format.role(session.role()) + " workspace");
        subtitle.getStyleClass().add("brand-subtitle");

        VBox brandBox = new VBox(1, brand, subtitle);
        brandBox.setAlignment(Pos.CENTER_LEFT);

        userLabel.setText(session.user().fullName() + "  (" + session.user().username() + ")");
        userLabel.getStyleClass().add("user-label");

        Button signOut = new Button("Sign out");
        signOut.getStyleClass().add("secondary-button");
        signOut.setOnAction(event -> logout());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(14, brandBox, spacer, userLabel, signOut);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header");

        buildNavBar();

        VBox top = new VBox(header, navBar);

        statusLabel.getStyleClass().add("status-bar");
        HBox bottom = new HBox(statusLabel);
        bottom.getStyleClass().add("footer");

        BorderPane shell = new BorderPane(content, top, null, bottom, null);
        shell.getStyleClass().add("workspace");

        Scene scene = new Scene(shell, WORKSPACE_WIDTH, WORKSPACE_HEIGHT);
        applyStyles(scene);
        stage.setTitle("UniHub - " + session.user().fullName());
        stage.setMinWidth(1000);
        stage.setMinHeight(660);
        stage.setScene(scene);
        stage.show();
        stage.setWidth(WORKSPACE_WIDTH);
        stage.setHeight(WORKSPACE_HEIGHT);

        showDashboard();
    }

    public void logout() {
        api.logout();
        showLogin();
    }

    // ------------------------------------------------------------------------ navigation

    public void showDashboard() {
        load("dashboard.fxml");
        setStatus("Signed in as " + Format.role(session.role()) + ".");
    }

    public void showCourseList() {
        load("courses.fxml");
    }

    public void showCourseDetails(int courseId) {
        CourseDetailsController controller = load("course-details.fxml");
        if (controller != null) {
            controller.open(courseId);
        }
    }

    public void showMyCourses() {
        load("my-courses.fxml");
    }

    public void showGrades() {
        load("grades.fxml");
    }

    public void showProfile() {
        load("profile.fxml");
    }

    public void showInstructorCourses() {
        load("instructor-courses.fxml");
    }

    public void showClassList(int courseId, String courseName) {
        ClassListController controller = load("class-list.fxml");
        if (controller != null) {
            controller.open(courseId, courseName);
        }
    }

    public void showCourseEnrollment(int courseId, String courseName) {
        CourseEnrollmentController controller = load("course-enrollment.fxml");
        if (controller != null) {
            controller.open(courseId, courseName);
        }
    }

    public void showAdminUsers() {
        load("admin-users.fxml");
    }

    public void showAdminCourses() {
        load("admin-courses.fxml");
    }

    public void showRegistrationSummary() {
        load("registration-summary.fxml");
    }

    public void showMessages() {
        load("messages.fxml");
    }

    public void showNotifications() {
        load("notifications.fxml");
    }

    public void showChangePassword() {
        load("change-password.fxml");
    }

    public void showAuditLog() {
        load("audit-log.fxml");
    }

    // ---------------------------------------------------------------------------- status

    /** Shows a one-line message in the footer of the shell. */
    public void setStatus(String message) {
        statusLabel.setText(message == null ? "" : message);
    }

    // ------------------------------------------------------------------------ accessors

    public Stage stage() {
        return stage;
    }

    public Session session() {
        return session;
    }

    public ApiClient api() {
        return api;
    }

    /** The window to attach dialogs to. */
    public javafx.stage.Window window() {
        return stage;
    }

    // ------------------------------------------------------------------------- internals

    private void buildNavBar() {
        navBar.getChildren().clear();
        navBar.getStyleClass().add("nav-bar");
        Role role = session.role();
        if (role == null) {
            return;
        }
        switch (role) {
            case STUDENT -> navBar.getChildren().addAll(
                    navButton("Dashboard", this::showDashboard),
                    navButton("Courses", this::showCourseList),
                    navButton("My courses", this::showMyCourses),
                    navButton("Grades", this::showGrades),
                    navButton("Messages", this::showMessages),
                    navButton("Notifications", this::showNotifications),
                    navButton("Profile", this::showProfile),
                    navButton("Password", this::showChangePassword));
            case INSTRUCTOR -> navBar.getChildren().addAll(
                    navButton("Dashboard", this::showDashboard),
                    navButton("My courses", this::showInstructorCourses),
                    navButton("Messages", this::showMessages),
                    navButton("Notifications", this::showNotifications),
                    navButton("Password", this::showChangePassword));
            case ADMIN -> navBar.getChildren().addAll(
                    navButton("Dashboard", this::showDashboard),
                    navButton("Users", this::showAdminUsers),
                    navButton("Courses", this::showAdminCourses),
                    navButton("Registration summary", this::showRegistrationSummary),
                    navButton("Notifications", this::showNotifications),
                    navButton("Audit log", this::showAuditLog),
                    navButton("Password", this::showChangePassword));
        }
    }

    private Button navButton(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("nav-button");
        button.setOnAction(event -> {
            setActive(button);
            action.run();
        });
        return button;
    }

    private void setActive(Button button) {
        if (activeNavButton != null) {
            activeNavButton.getStyleClass().remove("nav-button-active");
        }
        activeNavButton = button;
        if (button != null && !button.getStyleClass().contains("nav-button-active")) {
            button.getStyleClass().add("nav-button-active");
        }
    }

    /**
     * Loads a screen into the content area and returns its controller.
     *
     * <p>The footer message is cleared here, so a screen never opens showing the previous screen's
     * status text. Each screen writes its own message when its request answers.</p>
     */
    private <T> T load(String view) {
        Parent root = loadRoot(view);
        if (root == null) {
            return null;
        }
        content.getChildren().setAll(root);
        setStatus("");
        @SuppressWarnings("unchecked")
        T controller = (T) root.getProperties().get("controller");
        return controller;
    }

    private Parent loadRoot(String view) {
        URL url = ClientApp.class.getResource(VIEWS + view);
        if (url == null) {
            Dialogs.error(window(), "Screen missing", "The screen " + view + " is not in the client jar.");
            return null;
        }
        FXMLLoader loader = new FXMLLoader(url);
        loader.setControllerFactory(this::newController);
        try {
            Parent root = loader.load();
            root.getProperties().put("controller", loader.getController());
            return root;
        } catch (IOException | RuntimeException e) {
            Dialogs.error(window(), "Cannot open screen",
                    "The screen " + view + " could not be loaded.\n\n" + e.getMessage());
            return null;
        }
    }

    private Object newController(Class<?> type) {
        try {
            return type.getConstructor(AppNavigator.class).newInstance(this);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Screen controller needs a public constructor taking AppNavigator: " + type.getName(), e);
        }
    }

    private void applyStyles(Scene scene) {
        URL styles = ClientApp.class.getResource(STYLES);
        if (styles != null) {
            scene.getStylesheets().add(styles.toExternalForm());
        }
    }
}
