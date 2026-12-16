package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import edu.smartuniversity.client.ui.Format;
import edu.smartuniversity.client.ui.Tables;
import edu.smartuniversity.client.ui.Validation;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.responses.Response;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Administrator course management: the course table plus one form that creates, updates, deletes
 * and assigns an instructor.
 *
 * <p>The instructor picker combines GET_USERS users with the {@code instructors} profiles in the
 * same response, so it sends {@code instructors.instructor_id} instead of the account id.</p>
 */
public final class AdminCoursesController {

    private final AppNavigator nav;
    private final ObservableList<CourseDetails> courses = FXCollections.observableArrayList();
    private final ObservableList<InstructorOption> instructors = FXCollections.observableArrayList();
    private CourseDetails selected;

    @FXML
    private TableView<CourseDetails> coursesTable;

    @FXML
    private TextField courseNameField;

    @FXML
    private TextArea descriptionArea;

    @FXML
    private TextField capacityField;

    @FXML
    private TextField scheduleField;

    @FXML
    private ComboBox<InstructorOption> instructorBox;

    @FXML
    private Button newButton;

    @FXML
    private Button createButton;

    @FXML
    private Button updateButton;

    @FXML
    private Button deleteButton;

    @FXML
    private Button assignButton;

    @FXML
    private Button refreshButton;

    @FXML
    private ProgressIndicator progress;

    @FXML
    private Label statusLabel;

    public AdminCoursesController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Tables.columns(coursesTable,
                Tables.column("ID", 56, course -> String.valueOf(course.courseId())),
                Tables.column("Course", 220, course -> Format.text(course.courseName())),
                Tables.column("Instructor", 160, course -> Format.text(course.instructorName())),
                Tables.column("Schedule", 150, course -> Format.text(course.schedule())),
                Tables.column("Capacity", 80, course -> String.valueOf(course.capacity())),
                Tables.column("Enrolled", 80, course -> String.valueOf(course.enrolledCount())),
                Tables.column("Seats", 80, course -> Format.seats(course.availableSeats())));
        coursesTable.setItems(courses);
        coursesTable.setPlaceholder(new Label("No courses yet. Create the first one."));
        coursesTable.getSelectionModel().selectedItemProperty().addListener((obs, old, course) -> select(course));

        instructorBox.setItems(instructors);
        descriptionArea.setWrapText(true);

        setBusy(false);
        clearForm();
        Platform.runLater(() -> {
            loadInstructors();
            reload();
        });
    }

    @FXML
    private void onRefresh() {
        loadInstructors();
        reload();
    }

    @FXML
    private void onNew() {
        coursesTable.getSelectionModel().clearSelection();
        clearForm();
        showStatus("New course form ready.", false);
    }

    @FXML
    private void onCreate() {
        String courseName = text(courseNameField);
        String capacity = text(capacityField);
        String schedule = text(scheduleField);

        String problem = Validation.required(courseName, "Course name");
        if (problem == null) {
            problem = Validation.nonNegativeInt(capacity, "Capacity");
        }
        if (problem == null) {
            problem = Validation.required(schedule, "Schedule");
        }
        if (problem != null) {
            showStatus(problem, true);
            return;
        }

        setBusy(true);
        nav.api().createCourse(courseName, descriptionArea.getText(), Integer.parseInt(capacity), schedule,
                selectedInstructorId(),
                response -> {
                    setBusy(false);
                    if (!response.success()) {
                        Dialogs.failed(nav.window(), "Cannot create the course", response);
                        return;
                    }
                    showStatus(Responses.message(response), false);
                    clearForm();
                    reload();
                }, error -> {
                    setBusy(false);
                    Dialogs.networkFailed(nav.window(), error);
                });
    }

    @FXML
    private void onUpdate() {
        if (selected == null) {
            Dialogs.info(nav.window(), "Pick a course", "Select the course you want to change.");
            return;
        }
        String courseName = text(courseNameField);
        String capacity = text(capacityField);
        String schedule = text(scheduleField);

        String problem = Validation.required(courseName, "Course name");
        if (problem == null) {
            problem = Validation.nonNegativeInt(capacity, "Capacity");
        }
        if (problem == null) {
            problem = Validation.required(schedule, "Schedule");
        }
        if (problem == null && Integer.parseInt(capacity) < selected.enrolledCount()) {
            problem = "Capacity cannot be lower than the " + selected.enrolledCount() + " students already enrolled.";
        }
        if (problem != null) {
            showStatus(problem, true);
            return;
        }

        setBusy(true);
        nav.api().updateCourse(selected.courseId(), courseName, descriptionArea.getText(),
                Integer.parseInt(capacity), schedule,
                response -> {
                    setBusy(false);
                    if (!response.success()) {
                        Dialogs.failed(nav.window(), "Cannot update the course", response);
                        return;
                    }
                    showStatus(Responses.message(response), false);
                    reload();
                }, error -> {
                    setBusy(false);
                    Dialogs.networkFailed(nav.window(), error);
                });
    }

    @FXML
    private void onDelete() {
        if (selected == null) {
            Dialogs.info(nav.window(), "Pick a course", "Select the course you want to delete.");
            return;
        }
        boolean confirmed = Dialogs.confirm(nav.window(),
                "Delete " + Format.text(selected.courseName()) + "?",
                "The course is removed on the server. This cannot be undone.");
        if (!confirmed) {
            return;
        }
        setBusy(true);
        nav.api().deleteCourse(selected.courseId(), response -> {
            setBusy(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Cannot delete the course", response);
                return;
            }
            showStatus(Responses.message(response), false);
            clearForm();
            reload();
        }, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    @FXML
    private void onAssign() {
        if (selected == null) {
            Dialogs.info(nav.window(), "Pick a course", "Select the course you want to assign.");
            return;
        }
        InstructorOption option = instructorBox.getValue();
        Integer instructorId = option == null ? null : option.id();
        String who = instructorId == null ? "nobody" : option.label();
        boolean confirmed = Dialogs.confirm(nav.window(), "Assign " + who + "?",
                "This sets the instructor of " + Format.text(selected.courseName()) + " to " + who + ".");
        if (!confirmed) {
            return;
        }
        setBusy(true);
        nav.api().assignInstructor(selected.courseId(), instructorId, response -> {
            setBusy(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Cannot assign the instructor", response);
                return;
            }
            showStatus(Responses.message(response), false);
            reload();
        }, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void loadInstructors() {
        nav.api().getUsers(Role.INSTRUCTOR, response -> {
            if (!response.success()) {
                return;
            }
            List<UserSummary> loadedUsers =
                    Responses.list(response, ProtocolKeys.USERS, UserSummary.class);
            List<Instructor> loadedInstructors =
                    Responses.list(response, ProtocolKeys.INSTRUCTORS, Instructor.class);
            instructors.setAll(instructorOptions(loadedUsers, loadedInstructors));
            instructorBox.getSelectionModel().selectFirst();
        }, error -> {
            // The instructor list is a convenience; the course list still works without it.
        });
    }

    static List<InstructorOption> instructorOptions(List<UserSummary> users,
                                                    List<Instructor> instructorProfiles) {
        Map<Integer, Instructor> profilesByUserId = new HashMap<>();
        for (Instructor instructor : instructorProfiles) {
            profilesByUserId.put(instructor.userId(), instructor);
        }
        List<InstructorOption> options = new ArrayList<>();
        options.add(new InstructorOption(null, "(unassigned)"));
        for (UserSummary user : users) {
            Instructor instructor = profilesByUserId.get(user.userId());
            if (instructor != null) {
                options.add(new InstructorOption(instructor.instructorId(),
                        user.fullName() + " (#" + instructor.instructorId() + ")"));
            }
        }
        return options;
    }

    private void reload() {
        setBusy(true);
        nav.api().getCourses("", response -> {
            setBusy(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Cannot load the courses", response);
                return;
            }
            List<CourseDetails> loaded = Responses.list(response, ProtocolKeys.COURSES, CourseDetails.class);
            courses.setAll(loaded);
            showStatus(loaded.size() == 1 ? "1 course." : loaded.size() + " courses.", false);
            nav.setStatus(Responses.message(response));
        }, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void select(CourseDetails course) {
        selected = course;
        if (course == null) {
            return;
        }
        courseNameField.setText(course.courseName() == null ? "" : course.courseName());
        descriptionArea.setText(course.description() == null ? "" : course.description());
        capacityField.setText(String.valueOf(course.capacity()));
        scheduleField.setText(course.schedule() == null ? "" : course.schedule());
        selectInstructor(course.instructorId());
        showStatus("Editing course #" + course.courseId() + ".", false);
    }

    private void selectInstructor(Integer instructorId) {
        if (instructorId == null) {
            instructorBox.getSelectionModel().selectFirst();
            return;
        }
        for (InstructorOption option : instructors) {
            if (instructorId.equals(option.id())) {
                instructorBox.setValue(option);
                return;
            }
        }
        instructorBox.getSelectionModel().selectFirst();
    }

    private Integer selectedInstructorId() {
        InstructorOption option = instructorBox.getValue();
        return option == null ? null : option.id();
    }

    private void clearForm() {
        selected = null;
        courseNameField.clear();
        descriptionArea.clear();
        capacityField.clear();
        scheduleField.clear();
        instructorBox.getSelectionModel().selectFirst();
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        createButton.setDisable(busy);
        updateButton.setDisable(busy);
        deleteButton.setDisable(busy);
        assignButton.setDisable(busy);
        refreshButton.setDisable(busy);
        newButton.setDisable(busy);
    }

    private void showStatus(String message, boolean error) {
        statusLabel.setText(message == null ? "" : message);
        statusLabel.getStyleClass().removeAll("status-info", "status-error");
        statusLabel.getStyleClass().add(error ? "status-error" : "status-info");
    }

    private static String text(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    /** One entry of the instructor picker; {@code id == null} means "no instructor". */
    record InstructorOption(Integer id, String label) {

        @Override
        public String toString() {
            return label;
        }
    }
}
