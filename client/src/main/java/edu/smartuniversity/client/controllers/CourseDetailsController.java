package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import edu.smartuniversity.client.ui.Format;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.responses.Response;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;

/** One course in full: instructor, schedule, seats and the description, with a register action. */
public final class CourseDetailsController {

    private final AppNavigator nav;
    private int courseId;

    @FXML
    private Label titleLabel;

    @FXML
    private Label idValue;

    @FXML
    private Label instructorValue;

    @FXML
    private Label scheduleValue;

    @FXML
    private Label capacityValue;

    @FXML
    private Label enrolledValue;

    @FXML
    private Label availableValue;

    @FXML
    private TextArea descriptionArea;

    @FXML
    private Button registerButton;

    @FXML
    private Label statusLabel;

    public CourseDetailsController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        descriptionArea.setEditable(false);
        descriptionArea.setWrapText(true);
        registerButton.setVisible(nav.session().role() == Role.STUDENT);
        registerButton.setManaged(nav.session().role() == Role.STUDENT);
    }

    /** Loads one course; called by the navigator right after the screen is attached. */
    public void open(int courseId) {
        this.courseId = courseId;
        titleLabel.setText("Course details");
        reload();
    }

    @FXML
    private void onRegister() {
        boolean confirmed = Dialogs.confirm(nav.window(), "Register for this course?",
                "The server checks the seats and duplicate registrations before it saves anything.");
        if (!confirmed) {
            return;
        }
        registerButton.setDisable(true);
        nav.api().registerCourse(courseId, response -> {
            registerButton.setDisable(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Registration refused", response);
                return;
            }
            Dialogs.info(nav.window(), "Registered", Responses.message(response));
            reload();
        }, error -> {
            registerButton.setDisable(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    @FXML
    private void onBack() {
        nav.showCourseList();
    }

    private void reload() {
        statusLabel.setText("Loading...");
        nav.api().getCourseDetails(courseId, this::onCourse, error -> {
            statusLabel.setText("");
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void onCourse(Response response) {
        if (!response.success()) {
            statusLabel.setText(Responses.message(response));
            Dialogs.failed(nav.window(), "Cannot load this course", response);
            return;
        }
        CourseDetails course = Responses.object(response, ProtocolKeys.COURSE_DETAILS, CourseDetails.class);
        if (course == null) {
            statusLabel.setText("The server did not send the course details.");
            return;
        }
        titleLabel.setText(Format.text(course.courseName()));
        idValue.setText(String.valueOf(course.courseId()));
        instructorValue.setText(Format.text(course.instructorName()));
        scheduleValue.setText(Format.text(course.schedule()));
        capacityValue.setText(String.valueOf(course.capacity()));
        enrolledValue.setText(String.valueOf(course.enrolledCount()));
        availableValue.setText(Format.seats(course.availableSeats()));
        descriptionArea.setText(Format.text(course.description()).equals("-") ? "" : course.description());
        registerButton.setDisable(course.availableSeats() <= 0);
        statusLabel.setText(course.availableSeats() <= 0
                ? "This course is full."
                : course.availableSeats() + " seat(s) available.");
    }
}
