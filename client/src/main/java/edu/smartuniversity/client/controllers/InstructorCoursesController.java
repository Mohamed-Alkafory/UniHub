package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import edu.smartuniversity.client.ui.Format;
import edu.smartuniversity.client.ui.Tables;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.responses.Response;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;

import java.util.List;

/** The courses assigned to the signed-in instructor, and the way into their class lists. */
public final class InstructorCoursesController {

    private final AppNavigator nav;
    private final ObservableList<CourseDetails> courses = FXCollections.observableArrayList();

    @FXML
    private TableView<CourseDetails> coursesTable;

    @FXML
    private Button classListButton;

    @FXML
    private Button enrollmentButton;

    @FXML
    private Button refreshButton;

    @FXML
    private ProgressIndicator progress;

    @FXML
    private Label countLabel;

    public InstructorCoursesController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Tables.columns(coursesTable,
                Tables.column("ID", 56, course -> String.valueOf(course.courseId())),
                Tables.column("Course", 260, course -> Format.text(course.courseName())),
                Tables.column("Schedule", 180, course -> Format.text(course.schedule())),
                Tables.column("Capacity", 90, course -> String.valueOf(course.capacity())),
                Tables.column("Enrolled", 90, course -> String.valueOf(course.enrolledCount())),
                Tables.column("Seats", 90, course -> Format.seats(course.availableSeats())));
        coursesTable.setItems(courses);
        coursesTable.setPlaceholder(new Label("No courses are assigned to you yet."));
        coursesTable.setRowFactory(table -> {
            TableRow<CourseDetails> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    onClassList();
                }
            });
            return row;
        });
        setBusy(false);
        Platform.runLater(this::reload);
    }

    @FXML
    private void onRefresh() {
        reload();
    }

    @FXML
    private void onClassList() {
        CourseDetails selected = coursesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(nav.window(), "Pick a course", "Select one of your courses first.");
            return;
        }
        nav.showClassList(selected.courseId(), selected.courseName());
    }

    @FXML
    private void onEnrollment() {
        CourseDetails selected = coursesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(nav.window(), "Pick a course", "Select one of your courses first.");
            return;
        }
        nav.showCourseEnrollment(selected.courseId(), selected.courseName());
    }

    private void reload() {
        setBusy(true);
        nav.api().getAssignedCourses(this::onCourses, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void onCourses(Response response) {
        setBusy(false);
        if (!response.success()) {
            Dialogs.failed(nav.window(), "Cannot load your courses", response);
            return;
        }
        List<CourseDetails> loaded = Responses.list(response, ProtocolKeys.COURSES, CourseDetails.class);
        courses.setAll(loaded);
        countLabel.setText(loaded.size() == 1 ? "1 course" : loaded.size() + " courses");
        nav.setStatus(Responses.message(response));
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        classListButton.setDisable(busy);
        enrollmentButton.setDisable(busy);
        refreshButton.setDisable(busy);
    }
}
