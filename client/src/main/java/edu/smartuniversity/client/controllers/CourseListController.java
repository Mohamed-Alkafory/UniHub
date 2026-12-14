package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import edu.smartuniversity.client.ui.Format;
import edu.smartuniversity.client.ui.Tables;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.responses.Response;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

/**
 * Course catalogue for students: search, open the details of a course, register for one.
 *
 * <p>Typing filters the rows the client already holds; pressing Enter or Search asks the server for
 * a fresh list with its own {@code search} parameter.</p>
 */
public final class CourseListController {

    private final AppNavigator nav;
    private final ObservableList<CourseDetails> courses = FXCollections.observableArrayList();
    private final FilteredList<CourseDetails> visible = new FilteredList<>(courses, course -> true);

    @FXML
    private TextField searchField;

    @FXML
    private Button searchButton;

    @FXML
    private Button refreshButton;

    @FXML
    private Button detailsButton;

    @FXML
    private Button registerButton;

    @FXML
    private TableView<CourseDetails> coursesTable;

    @FXML
    private ProgressIndicator progress;

    @FXML
    private Label countLabel;

    public CourseListController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Tables.columns(coursesTable,
                Tables.column("ID", 56, course -> String.valueOf(course.courseId())),
                Tables.column("Course", 230, course -> Format.text(course.courseName())),
                Tables.column("Instructor", 160, course -> Format.text(course.instructorName())),
                Tables.column("Schedule", 160, course -> Format.text(course.schedule())),
                Tables.column("Capacity", 80, course -> String.valueOf(course.capacity())),
                Tables.column("Enrolled", 80, course -> String.valueOf(course.enrolledCount())),
                Tables.column("Seats", 90, course -> Format.seats(course.availableSeats())));
        coursesTable.setItems(visible);
        coursesTable.setPlaceholder(new Label("No courses to show yet."));
        coursesTable.setRowFactory(table -> {
            TableRow<CourseDetails> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    onDetails();
                }
            });
            return row;
        });

        searchField.textProperty().addListener((obs, old, value) -> visible.setPredicate(course -> matches(course, value)));

        boolean student = nav.session().role() == Role.STUDENT;
        registerButton.setVisible(student);
        registerButton.setManaged(student);

        setBusy(false);
        Platform.runLater(this::reload);
    }

    @FXML
    private void onSearch() {
        reload();
    }

    @FXML
    private void onRefresh() {
        searchField.clear();
        reload();
    }

    @FXML
    private void onDetails() {
        CourseDetails selected = coursesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(nav.window(), "Pick a course", "Select a course in the list first.");
            return;
        }
        nav.showCourseDetails(selected.courseId());
    }

    @FXML
    private void onRegister() {
        CourseDetails selected = coursesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(nav.window(), "Pick a course", "Select a course in the list first.");
            return;
        }
        boolean confirmed = Dialogs.confirm(nav.window(), "Register for " + Format.text(selected.courseName()) + "?",
                "The server checks the seats and duplicate registrations before it saves anything.");
        if (!confirmed) {
            return;
        }
        setBusy(true);
        nav.api().registerCourse(selected.courseId(), response -> {
            setBusy(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Registration refused", response);
                return;
            }
            Dialogs.info(nav.window(), "Registered",
                    "You are registered in " + Format.text(selected.courseName()) + ".");
            reload();
        }, this::onNetworkError);
    }

    private void reload() {
        setBusy(true);
        countLabel.setText("");
        nav.api().getCourses(searchField.getText(), this::onCourses, this::onNetworkError);
    }

    private void onCourses(Response response) {
        setBusy(false);
        if (!response.success()) {
            Dialogs.failed(nav.window(), "Cannot load the course list", response);
            return;
        }
        List<CourseDetails> loaded = Responses.list(response, ProtocolKeys.COURSES, CourseDetails.class);
        courses.setAll(loaded);
        countLabel.setText(loaded.size() == 1 ? "1 course" : loaded.size() + " courses");
        nav.setStatus(Responses.message(response));
    }

    private void onNetworkError(Throwable error) {
        setBusy(false);
        Dialogs.networkFailed(nav.window(), error);
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        searchButton.setDisable(busy);
        refreshButton.setDisable(busy);
        detailsButton.setDisable(busy);
        registerButton.setDisable(busy);
    }

    private static boolean matches(CourseDetails course, String text) {
        if (text == null || text.isBlank()) {
            return true;
        }
        String needle = text.trim().toLowerCase();
        return contains(course.courseName(), needle)
                || contains(course.instructorName(), needle)
                || contains(course.schedule(), needle);
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase().contains(needle);
    }
}
