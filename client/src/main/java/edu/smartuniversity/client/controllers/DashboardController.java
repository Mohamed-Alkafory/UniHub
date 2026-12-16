package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Format;
import edu.smartuniversity.client.ui.Session;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.UserSummary;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

/**
 * Landing screen after login: the account card plus a tile per action that role may take. The
 * tiles are the same operations the navigation bar offers, written out as sentences.
 */
public final class DashboardController {

    private final AppNavigator nav;

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label roleLabel;

    @FXML
    private Label nameLabel;

    @FXML
    private Label accountLabel;

    @FXML
    private Label emailLabel;

    @FXML
    private FlowPane tileBox;

    public DashboardController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Session session = nav.session();
        UserSummary user = session.user();

        welcomeLabel.setText(user == null ? "Welcome" : "Welcome, " + user.fullName());
        roleLabel.setText(Format.role(session.role()) + " dashboard");
        nameLabel.setText(user == null ? "-" : Format.text(user.fullName()));
        accountLabel.setText(user == null ? "-" : Format.text(user.username()) + "   ·   account #" + user.userId());
        emailLabel.setText(user == null ? "-" : Format.text(user.email()));

        buildTiles(session.role());
    }

    private void buildTiles(Role role) {
        tileBox.getChildren().clear();
        if (role == null) {
            return;
        }
        switch (role) {
            case STUDENT -> {
                addTile("Browse courses",
                        "Search the catalogue, open a course and register for it.", nav::showCourseList);
                addTile("My courses",
                        "What you are registered in, and dropping a course.", nav::showMyCourses);
                addTile("Grades",
                        "Your results for every course that has a grade.", nav::showGrades);
                addTile("Profile",
                        "Update your name, email, department and academic year.", nav::showProfile);
            }
            case INSTRUCTOR -> {
                addTile("My courses",
                        "The courses assigned to you, with their class lists.", nav::showInstructorCourses);
                addTile("Grade entry",
                        "Pick a course, then enter or update a student's grade.", nav::showInstructorCourses);
            }
            case ADMIN -> {
                addTile("Users",
                        "Create, edit and delete student and instructor accounts.", nav::showAdminUsers);
                addTile("Courses",
                        "Create, update and delete courses, and assign instructors.", nav::showAdminCourses);
                addTile("Registration summary",
                        "How many seats each course filled and how many are left.", nav::showRegistrationSummary);
            }
        }
    }

    private void addTile(String title, String description, Runnable action) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("tile-title");

        Label descriptionLabel = new Label(description);
        descriptionLabel.getStyleClass().add("tile-text");
        descriptionLabel.setWrapText(true);

        Button open = new Button("Open");
        open.getStyleClass().add("primary-button");
        open.setOnAction(event -> action.run());

        VBox tile = new VBox(8, titleLabel, descriptionLabel, open);
        tile.getStyleClass().add("tile");
        tile.setPrefWidth(240);
        tile.setMinHeight(152);
        tileBox.getChildren().add(tile);
    }
}
