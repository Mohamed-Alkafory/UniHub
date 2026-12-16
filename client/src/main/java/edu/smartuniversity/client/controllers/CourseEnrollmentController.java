package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import edu.smartuniversity.client.ui.Format;
import edu.smartuniversity.client.ui.Tables;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.EnrolledStudent;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.responses.Response;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableView;

import java.util.List;

/**
 * Course enrollment view for instructors: the course summary and everyone registered in it,
 * read-only, in one response (GET_COURSE_ENROLLMENT).
 */
public final class CourseEnrollmentController {

    private final AppNavigator nav;
    private final ObservableList<EnrolledStudent> students = FXCollections.observableArrayList();

    private int courseId;

    @FXML
    private Label titleLabel;

    @FXML
    private Label instructorValue;

    @FXML
    private Label scheduleValue;

    @FXML
    private Label seatsValue;

    @FXML
    private TableView<EnrolledStudent> studentsTable;

    @FXML
    private Button refreshButton;

    @FXML
    private ProgressIndicator progress;

    @FXML
    private Label statusLabel;

    public CourseEnrollmentController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Tables.columns(studentsTable,
                Tables.column("Student ID", 90, student -> String.valueOf(student.studentId())),
                Tables.column("Name", 220, student -> Format.text(student.fullName())),
                Tables.column("Department", 160, student -> Format.text(student.department())),
                Tables.column("Year", 60, student -> String.valueOf(student.academicYear())),
                Tables.column("Status", 100, student -> Format.status(student.status())),
                Tables.column("Grade", 80, student -> Format.text(student.grade())));
        studentsTable.setItems(students);
        studentsTable.setPlaceholder(new Label("Nobody is registered in this course yet."));
        setBusy(false);
    }

    /** Opens one course; called by the navigator right after the screen opens. */
    public void open(int courseId, String courseName) {
        this.courseId = courseId;
        titleLabel.setText("Enrollment - " + Format.text(courseName));
        reload();
    }

    @FXML
    private void onRefresh() {
        reload();
    }

    @FXML
    private void onBack() {
        nav.showInstructorCourses();
    }

    private void reload() {
        setBusy(true);
        nav.api().getCourseEnrollment(courseId, this::onEnrollment, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void onEnrollment(Response response) {
        setBusy(false);
        if (!response.success()) {
            Dialogs.failed(nav.window(), "Cannot load this course", response);
            return;
        }
        CourseDetails course = Responses.object(response, ProtocolKeys.COURSE_DETAILS, CourseDetails.class);
        if (course != null) {
            instructorValue.setText(Format.text(course.instructorName()));
            scheduleValue.setText(Format.text(course.schedule()));
            seatsValue.setText(course.enrolledCount() + " of " + course.capacity() + " seats taken ("
                    + course.availableSeats() + " left)");
        }
        List<EnrolledStudent> loaded = Responses.list(response, ProtocolKeys.ENROLLED_STUDENTS, EnrolledStudent.class);
        students.setAll(loaded);
        statusLabel.setText(loaded.size() == 1 ? "1 student enrolled." : loaded.size() + " students enrolled.");
        nav.setStatus(Responses.message(response));
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        refreshButton.setDisable(busy);
    }
}
