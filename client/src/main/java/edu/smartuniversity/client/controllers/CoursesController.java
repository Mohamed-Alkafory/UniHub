package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.network.ClientNetwork;
import edu.smartuniversity.client.network.NetworkException;
import edu.smartuniversity.client.session.Session;
import edu.smartuniversity.client.util.SceneNavigator;
import edu.smartuniversity.shared.models.CourseDetails;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;

public final class CoursesController {

    @FXML
    private Label welcomeLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private TableView<CourseDetails> coursesTable;
    @FXML
    private TableColumn<CourseDetails, Number> colId;
    @FXML
    private TableColumn<CourseDetails, String> colName;
    @FXML
    private TableColumn<CourseDetails, String> colInstructor;
    @FXML
    private TableColumn<CourseDetails, String> colSchedule;
    @FXML
    private TableColumn<CourseDetails, Number> colCapacity;
    @FXML
    private TableColumn<CourseDetails, Number> colEnrolled;
    @FXML
    private TableColumn<CourseDetails, Number> colAvailable;

    private final ObservableList<CourseDetails> rows = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        Session s = Session.getInstance();
        welcomeLabel.setText(s.getFullName() != null ? "Welcome, " + s.getFullName() : "");

        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().courseId()));
        colName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().courseName()));
        colInstructor.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().instructorName() == null ? "-" : d.getValue().instructorName()));
        colSchedule.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().schedule() == null ? "-" : d.getValue().schedule()));
        colCapacity.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().capacity()));
        colEnrolled.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().enrolledCount()));
        colAvailable.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().availableSeats()));

        coursesTable.setItems(rows);
        loadCourses();
    }

    private void loadCourses() {
        statusLabel.setText("Loading courses...");
        String token = Session.getInstance().getSessionToken();
        ClientNetwork.getInstance().getCourses(token,
                response -> {
                    if (!response.success()) {
                        statusLabel.setText(response.message());
                        return;
                    }
                    var list = response.list("courses");
                    rows.clear();
                    for (Object o : list) {
                        if (o instanceof CourseDetails cd) {
                            rows.add(cd);
                        }
                    }
                    statusLabel.setText("Loaded " + rows.size() + " course(s).");
                },
                error -> {
                    String msg = error instanceof NetworkException ne ? ne.getMessage() : "Network error.";
                    statusLabel.setText(msg);
                });
    }

    @FXML
    private void onLogout() {
        Session.getInstance().clear();
        try {
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            SceneNavigator.goTo(stage, "login.fxml");
        } catch (Exception e) {
            statusLabel.setText("Failed to go back to login.");
        }
    }
}
