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
import javafx.scene.control.TableView;

import java.util.List;

/** The courses a student is registered in, with the drop action. */
public final class MyCoursesController {

    private final AppNavigator nav;
    private final ObservableList<CourseDetails> courses = FXCollections.observableArrayList();

    @FXML
    private TableView<CourseDetails> coursesTable;

    @FXML
    private Button dropButton;

    @FXML
    private Button refreshButton;

    @FXML
    private ProgressIndicator progress;

    @FXML
    private Label countLabel;

    public MyCoursesController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Tables.columns(coursesTable,
                Tables.column("ID", 56, course -> String.valueOf(course.courseId())),
                Tables.column("Course", 250, course -> Format.text(course.courseName())),
                Tables.column("Instructor", 170, course -> Format.text(course.instructorName())),
                Tables.column("Schedule", 170, course -> Format.text(course.schedule())),
                Tables.column("Seats", 90, course -> Format.seats(course.availableSeats())));
        coursesTable.setItems(courses);
        coursesTable.setPlaceholder(new Label("You are not registered in any course yet."));
        setBusy(false);
        Platform.runLater(this::reload);
    }

    @FXML
    private void onRefresh() {
        reload();
    }

    @FXML
    private void onDrop() {
        CourseDetails selected = coursesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(nav.window(), "Pick a course", "Select one of your courses first.");
            return;
        }
        boolean confirmed = Dialogs.confirm(nav.window(), "Drop " + Format.text(selected.courseName()) + "?",
                "The enrollment is marked as dropped and the seat goes back to the course.");
        if (!confirmed) {
            return;
        }
        setBusy(true);
        nav.api().dropCourse(selected.courseId(), response -> {
            setBusy(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Cannot drop this course", response);
                return;
            }
            nav.setStatus(Responses.message(response));
            reload();
        }, this::onNetworkError);
    }

    private void reload() {
        setBusy(true);
        nav.api().getMyCourses(this::onCourses, this::onNetworkError);
    }

    private void onCourses(Response response) {
        setBusy(false);
        if (!response.success()) {
            Dialogs.failed(nav.window(), "Cannot load your courses", response);
            return;
        }
        List<CourseDetails> loaded = Responses.list(response, ProtocolKeys.COURSES, CourseDetails.class);
        courses.setAll(loaded);
        countLabel.setText(loaded.size() == 1 ? "1 registered course" : loaded.size() + " registered courses");
        nav.setStatus(Responses.message(response));
    }

    private void onNetworkError(Throwable error) {
        setBusy(false);
        Dialogs.networkFailed(nav.window(), error);
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        dropButton.setDisable(busy);
        refreshButton.setDisable(busy);
    }
}
