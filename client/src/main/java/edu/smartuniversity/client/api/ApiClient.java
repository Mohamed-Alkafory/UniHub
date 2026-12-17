package edu.smartuniversity.client.api;

import edu.smartuniversity.client.network.ClientNetwork;
import edu.smartuniversity.client.ui.Session;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;
import java.util.function.Consumer;

/**
 * Every server operation the screens need, in one place: it builds the {@link Request} with the
 * documented parameter names and hands it to {@link ClientNetwork}, which runs the socket exchange
 * on a background thread and calls back on the JavaFX application thread.
 *
 * <p>Controllers never build requests and never touch the socket. The wire contract is
 * {@code docs/protocol.md}.</p>
 */
public final class ApiClient {

    private final ClientNetwork network;
    private final Session session;

    public ApiClient(ClientNetwork network, Session session) {
        this.network = network;
        this.session = session;
    }

    // ------------------------------------------------------------------ authentication

    public void login(String username, String password,
                      Consumer<Response> onResponse, Consumer<Throwable> onError) {
        network.login(username, password, onResponse, onError);
    }

    /** Best-effort LOGOUT: the server ignores unknown tokens, and the screen changes either way. */
    public void logout() {
        String token = session.sessionToken();
        if (token == null) {
            return;
        }
        network.sendAsync(Request.request(Operation.LOGOUT, ProtocolKeys.SESSION_TOKEN, token),
                response -> {
                }, error -> {
                });
    }

    // ------------------------------------------------------------------------- student

    public void getProfile(Consumer<Response> onResponse, Consumer<Throwable> onError) {
        send(Operation.GET_PROFILE, studentParameters(), onResponse, onError);
    }

    public void updateProfile(String fullName, String email, String department, int academicYear,
                              Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = studentParameters();
        parameters.put(ProtocolKeys.FULL_NAME, fullName);
        parameters.put(ProtocolKeys.EMAIL, email);
        parameters.put(ProtocolKeys.DEPARTMENT, department);
        parameters.put(ProtocolKeys.ACADEMIC_YEAR, academicYear);
        send(Operation.UPDATE_PROFILE, parameters, onResponse, onError);
    }

    /** @param search optional text; the server filters by course name when it is not blank */
    public void getCourses(String search, Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = session.parameters();
        if (search != null && !search.isBlank()) {
            parameters.put(ProtocolKeys.SEARCH, search.trim());
        }
        send(Operation.GET_COURSES, parameters, onResponse, onError);
    }

    public void getCourseDetails(int courseId, Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = session.parameters();
        parameters.put(ProtocolKeys.COURSE_ID, courseId);
        send(Operation.GET_COURSE_DETAILS, parameters, onResponse, onError);
    }

    public void registerCourse(int courseId, Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = studentParameters();
        parameters.put(ProtocolKeys.COURSE_ID, courseId);
        send(Operation.REGISTER_COURSE, parameters, onResponse, onError);
    }

    public void dropCourse(int courseId, Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = studentParameters();
        parameters.put(ProtocolKeys.COURSE_ID, courseId);
        send(Operation.DROP_COURSE, parameters, onResponse, onError);
    }

    public void getMyCourses(Consumer<Response> onResponse, Consumer<Throwable> onError) {
        send(Operation.GET_MY_COURSES, studentParameters(), onResponse, onError);
    }

    public void viewGrades(Consumer<Response> onResponse, Consumer<Throwable> onError) {
        send(Operation.VIEW_GRADES, studentParameters(), onResponse, onError);
    }

    // ---------------------------------------------------------------------- instructor

    public void getAssignedCourses(Consumer<Response> onResponse, Consumer<Throwable> onError) {
        send(Operation.GET_ASSIGNED_COURSES, instructorParameters(), onResponse, onError);
    }

    public void getClassList(int courseId, Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = instructorParameters();
        parameters.put(ProtocolKeys.COURSE_ID, courseId);
        send(Operation.GET_CLASS_LIST, parameters, onResponse, onError);
    }

    public void getCourseEnrollment(int courseId, Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = instructorParameters();
        parameters.put(ProtocolKeys.COURSE_ID, courseId);
        send(Operation.GET_COURSE_ENROLLMENT, parameters, onResponse, onError);
    }

    public void updateGrade(int enrollmentId, String grade, String remarks,
                            Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = instructorParameters();
        parameters.put(ProtocolKeys.ENROLLMENT_ID, enrollmentId);
        parameters.put(ProtocolKeys.GRADE, grade);
        if (remarks != null && !remarks.isBlank()) {
            parameters.put(ProtocolKeys.REMARKS, remarks.trim());
        }
        send(Operation.UPDATE_GRADE, parameters, onResponse, onError);
    }

    // -------------------------------------------------------------------- administrator

    /** @param role optional role filter; {@code null} asks for every account */
    public void getUsers(Role role, Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = session.parameters();
        if (role != null) {
            parameters.put(ProtocolKeys.ROLE, role);
        }
        send(Operation.GET_USERS, parameters, onResponse, onError);
    }

    public void createUser(String username, String password, String fullName, String email, Role role,
                           String department, Integer academicYear,
                           Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = session.parameters();
        parameters.put(ProtocolKeys.USERNAME, username);
        parameters.put(ProtocolKeys.PASSWORD, password);
        parameters.put(ProtocolKeys.FULL_NAME, fullName);
        parameters.put(ProtocolKeys.EMAIL, email);
        parameters.put(ProtocolKeys.ROLE, role);
        if (department != null && !department.isBlank()) {
            parameters.put(ProtocolKeys.DEPARTMENT, department);
        }
        if (academicYear != null) {
            parameters.put(ProtocolKeys.ACADEMIC_YEAR, academicYear);
        }
        send(Operation.CREATE_USER, parameters, onResponse, onError);
    }

    public void updateUser(int userId, String fullName, String email, String department,
                           Integer academicYear,
                           Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = session.parameters();
        parameters.put(ProtocolKeys.USER_ID, userId);
        parameters.put(ProtocolKeys.FULL_NAME, fullName);
        parameters.put(ProtocolKeys.EMAIL, email);
        if (department != null && !department.isBlank()) {
            parameters.put(ProtocolKeys.DEPARTMENT, department);
        }
        if (academicYear != null) {
            parameters.put(ProtocolKeys.ACADEMIC_YEAR, academicYear);
        }
        send(Operation.UPDATE_USER, parameters, onResponse, onError);
    }

    public void deleteUser(int userId, Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = session.parameters();
        parameters.put(ProtocolKeys.USER_ID, userId);
        send(Operation.DELETE_USER, parameters, onResponse, onError);
    }

    public void createCourse(String courseName, String description, int capacity, String schedule,
                             Integer instructorId,
                             Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = session.parameters();
        parameters.put(ProtocolKeys.COURSE_NAME, courseName);
        parameters.put(ProtocolKeys.DESCRIPTION, description == null ? "" : description);
        parameters.put(ProtocolKeys.CAPACITY, capacity);
        parameters.put(ProtocolKeys.SCHEDULE, schedule);
        if (instructorId != null) {
            parameters.put(ProtocolKeys.INSTRUCTOR_ID, instructorId);
        }
        send(Operation.CREATE_COURSE, parameters, onResponse, onError);
    }

    public void updateCourse(int courseId, String courseName, String description, int capacity,
                             String schedule,
                             Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = session.parameters();
        parameters.put(ProtocolKeys.COURSE_ID, courseId);
        parameters.put(ProtocolKeys.COURSE_NAME, courseName);
        parameters.put(ProtocolKeys.DESCRIPTION, description == null ? "" : description);
        parameters.put(ProtocolKeys.CAPACITY, capacity);
        parameters.put(ProtocolKeys.SCHEDULE, schedule);
        send(Operation.UPDATE_COURSE, parameters, onResponse, onError);
    }

    public void deleteCourse(int courseId, Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = session.parameters();
        parameters.put(ProtocolKeys.COURSE_ID, courseId);
        send(Operation.DELETE_COURSE, parameters, onResponse, onError);
    }

    /** @param instructorId the new instructor, or {@code null} to unassign the course */
    public void assignInstructor(int courseId, Integer instructorId,
                                 Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = session.parameters();
        parameters.put(ProtocolKeys.COURSE_ID, courseId);
        parameters.put(ProtocolKeys.INSTRUCTOR_ID, instructorId);
        send(Operation.ASSIGN_INSTRUCTOR, parameters, onResponse, onError);
    }

    public void getRegistrationSummary(Consumer<Response> onResponse, Consumer<Throwable> onError) {
        send(Operation.GET_REGISTRATION_SUMMARY, session.parameters(), onResponse, onError);
    }

    // ------------------------------------------- optional advanced features (bonus)

    /** Administrator only: the accounts that are signed in right now. */
    public void getConnectedUsers(Consumer<Response> onResponse, Consumer<Throwable> onError) {
        send(Operation.GET_CONNECTED_USERS, session.parameters(), onResponse, onError);
    }

    /** Administrator only: the registration summary rendered as CSV text. */
    public void exportRegistrationReport(Consumer<Response> onResponse,
                                         Consumer<Throwable> onError) {
        send(Operation.EXPORT_REGISTRATION_REPORT, session.parameters(), onResponse, onError);
    }

    /** Administrator only: the audit trail, newest entry first. */
    public void getAuditLog(Consumer<Response> onResponse, Consumer<Throwable> onError) {
        send(Operation.GET_AUDIT_LOG, session.parameters(), onResponse, onError);
    }

    /** Student/instructor: send a chat message to another account. */
    public void sendMessage(int recipientUserId, String text,
                            Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = session.parameters();
        parameters.put(ProtocolKeys.RECIPIENT_USER_ID, recipientUserId);
        parameters.put(ProtocolKeys.TEXT, text);
        send(Operation.SEND_MESSAGE, parameters, onResponse, onError);
    }

    /** Student/instructor: the messages this account sent or received. */
    public void getMessages(Consumer<Response> onResponse, Consumer<Throwable> onError) {
        send(Operation.GET_MESSAGES, session.parameters(), onResponse, onError);
    }

    /** Student/instructor: the accounts this user may message. */
    public void getChatContacts(Consumer<Response> onResponse, Consumer<Throwable> onError) {
        send(Operation.GET_CHAT_CONTACTS, session.parameters(), onResponse, onError);
    }

    /** The newest notifications for the signed-in account. */
    public void getNotifications(Consumer<Response> onResponse, Consumer<Throwable> onError) {
        send(Operation.GET_NOTIFICATIONS, session.parameters(), onResponse, onError);
    }

    /** Change this account's own password. */
    public void changePassword(String oldPassword, String newPassword,
                               Consumer<Response> onResponse, Consumer<Throwable> onError) {
        Map<String, Object> parameters = session.parameters();
        parameters.put(ProtocolKeys.OLD_PASSWORD, oldPassword);
        parameters.put(ProtocolKeys.NEW_PASSWORD, newPassword);
        send(Operation.CHANGE_PASSWORD, parameters, onResponse, onError);
    }

    // ------------------------------------------------------------------------ plumbing

    private Map<String, Object> studentParameters() {
        Map<String, Object> parameters = session.parameters();
        parameters.put(ProtocolKeys.STUDENT_ID, session.studentId());
        return parameters;
    }

    private Map<String, Object> instructorParameters() {
        Map<String, Object> parameters = session.parameters();
        parameters.put(ProtocolKeys.INSTRUCTOR_ID, session.instructorId());
        return parameters;
    }

    private void send(Operation operation, Map<String, Object> parameters,
                      Consumer<Response> onResponse, Consumer<Throwable> onError) {
        network.sendAsync(new Request(operation, parameters), onResponse, onError);
    }
}
