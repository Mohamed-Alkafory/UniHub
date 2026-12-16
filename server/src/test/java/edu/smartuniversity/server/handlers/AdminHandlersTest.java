package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.RegistrationSummary;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminHandlersTest {

    private static final UserSummary SUMMARY =
            new UserSummary(5, "sara", "Sara Ali", "sara@uni.edu", Role.STUDENT);
    private static final Instructor INSTRUCTOR =
            new Instructor(3, 7, "Computer Science");
    private static final Course COURSE =
            new Course(1, "Data Structures", "Lists", 10, 3, "Mon 10:00");
    private static final RegistrationSummary REGISTRATION =
            new RegistrationSummary(1, "Data Structures", "Dr. Mona", 10, 4, 6);
    private static final Session SESSION = new Session("token",
            new UserSummary(1, "admin", "Admin", "admin@uni.edu", Role.ADMIN));

    @Test
    void getUsersPassesANullRoleWhenNoFilterIsSent() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new GetUsersHandler(service)
                .handle(Request.of(Operation.GET_USERS), SESSION);

        assertTrue(response.success());
        assertNull(service.lastRole);
        assertEquals(List.of(SUMMARY), response.list(ProtocolKeys.USERS));
        assertEquals(List.of(INSTRUCTOR), response.list(ProtocolKeys.INSTRUCTORS));
    }

    @Test
    void getUsersParsesRoleEnumsAndNames() throws Exception {
        StubAdminService enumService = new StubAdminService();
        new GetUsersHandler(enumService).handle(
                Request.request(Operation.GET_USERS, ProtocolKeys.ROLE, Role.INSTRUCTOR),
                SESSION);
        assertEquals(Role.INSTRUCTOR, enumService.lastRole);

        StubAdminService textService = new StubAdminService();
        new GetUsersHandler(textService).handle(
                Request.request(Operation.GET_USERS, ProtocolKeys.ROLE, "student"),
                SESSION);
        assertEquals(Role.STUDENT, textService.lastRole);
    }

    @Test
    void getUsersRejectsAnUnknownRole() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new GetUsersHandler(service).handle(
                Request.request(Operation.GET_USERS, ProtocolKeys.ROLE, "WIZARD"), SESSION);

        assertFalse(response.success());
        assertEquals("INVALID_REQUEST", response.string("errorCode"));
        assertNull(service.lastRole);
    }

    @Test
    void createUserPassesEveryFieldToTheService() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new CreateUserHandler(service).handle(
                Request.request(Operation.CREATE_USER,
                        ProtocolKeys.USERNAME, "sara",
                        ProtocolKeys.PASSWORD, "secret1",
                        ProtocolKeys.FULL_NAME, "Sara Ali",
                        ProtocolKeys.EMAIL, "sara@uni.edu",
                        ProtocolKeys.ROLE, Role.STUDENT,
                        ProtocolKeys.DEPARTMENT, "CS",
                        ProtocolKeys.ACADEMIC_YEAR, 2),
                SESSION);

        assertTrue(response.success());
        assertEquals("sara", service.lastUsername);
        assertEquals("secret1", service.lastPassword);
        assertEquals(Role.STUDENT, service.lastRole);
        assertEquals("CS", service.lastDepartment);
        assertEquals(2, service.lastAcademicYear);
        assertEquals(SUMMARY, response.get(ProtocolKeys.USER_SUMMARY));
    }

    @Test
    void createUserWithoutAPasswordIsAnInvalidRequest() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new CreateUserHandler(service).handle(
                Request.request(Operation.CREATE_USER,
                        ProtocolKeys.USERNAME, "sara",
                        ProtocolKeys.FULL_NAME, "Sara Ali",
                        ProtocolKeys.EMAIL, "sara@uni.edu",
                        ProtocolKeys.ROLE, Role.STUDENT),
                SESSION);

        assertFalse(response.success());
        assertEquals("INVALID_REQUEST", response.string("errorCode"));
        assertNull(service.lastUsername);
    }

    @Test
    void createUserMapsDuplicate() throws Exception {
        StubAdminService service = new StubAdminService();
        service.failure = new ServiceException("That email is already in use.", "DUPLICATE");
        Response response = new CreateUserHandler(service).handle(
                Request.request(Operation.CREATE_USER,
                        ProtocolKeys.USERNAME, "sara",
                        ProtocolKeys.PASSWORD, "secret1",
                        ProtocolKeys.FULL_NAME, "Sara Ali",
                        ProtocolKeys.EMAIL, "sara@uni.edu",
                        ProtocolKeys.ROLE, Role.STUDENT),
                SESSION);

        assertFalse(response.success());
        assertEquals("DUPLICATE", response.string("errorCode"));
    }

    @Test
    void updateUserPassesOptionalProfileFields() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new UpdateUserHandler(service).handle(
                Request.request(Operation.UPDATE_USER,
                        ProtocolKeys.USER_ID, 5,
                        ProtocolKeys.FULL_NAME, "Sara Updated",
                        ProtocolKeys.EMAIL, "sara@uni.edu",
                        ProtocolKeys.DEPARTMENT, "IS",
                        ProtocolKeys.ACADEMIC_YEAR, 3),
                SESSION);

        assertTrue(response.success());
        assertEquals(5, service.lastUserId);
        assertEquals("Sara Updated", service.lastFullName);
        assertEquals("IS", service.lastDepartment);
        assertEquals(3, service.lastAcademicYear);
        assertEquals(SUMMARY, response.get(ProtocolKeys.USER_SUMMARY));
    }

    @Test
    void updateUserWithoutAnIdIsAnInvalidRequest() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new UpdateUserHandler(service).handle(
                Request.request(Operation.UPDATE_USER,
                        ProtocolKeys.FULL_NAME, "Sara",
                        ProtocolKeys.EMAIL, "sara@uni.edu"),
                SESSION);

        assertFalse(response.success());
        assertEquals("INVALID_REQUEST", response.string("errorCode"));
        assertEquals(-1, service.lastUserId);
    }

    @Test
    void deleteUserPassesTheId() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new DeleteUserHandler(service).handle(
                Request.request(Operation.DELETE_USER, ProtocolKeys.USER_ID, 5), SESSION);

        assertTrue(response.success());
        assertEquals(5, service.lastUserId);
    }

    @Test
    void createCoursePassesInstructorAndOptionalDescription() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new CreateCourseHandler(service).handle(
                Request.request(Operation.CREATE_COURSE,
                        ProtocolKeys.COURSE_NAME, "Data Structures",
                        ProtocolKeys.DESCRIPTION, "Lists",
                        ProtocolKeys.CAPACITY, 10,
                        ProtocolKeys.SCHEDULE, "Mon 10:00",
                        ProtocolKeys.INSTRUCTOR_ID, 3),
                SESSION);

        assertTrue(response.success());
        assertEquals("Data Structures", service.lastCourseName);
        assertEquals(10, service.lastCapacity);
        assertEquals(3, service.lastInstructorId);
        assertEquals(COURSE, response.get(ProtocolKeys.COURSE));
    }

    @Test
    void createCourseWithoutCapacityIsAnInvalidRequest() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new CreateCourseHandler(service).handle(
                Request.request(Operation.CREATE_COURSE,
                        ProtocolKeys.COURSE_NAME, "Data Structures",
                        ProtocolKeys.SCHEDULE, "Mon 10:00"),
                SESSION);

        assertFalse(response.success());
        assertEquals("INVALID_REQUEST", response.string("errorCode"));
    }

    @Test
    void updateCoursePassesTheIdAndFields() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new UpdateCourseHandler(service).handle(
                Request.request(Operation.UPDATE_COURSE,
                        ProtocolKeys.COURSE_ID, 1,
                        ProtocolKeys.COURSE_NAME, "Data Structures",
                        ProtocolKeys.CAPACITY, 10,
                        ProtocolKeys.SCHEDULE, "Mon 10:00"),
                SESSION);

        assertTrue(response.success());
        assertEquals(1, service.lastCourseId);
        assertEquals(COURSE, response.get(ProtocolKeys.COURSE));
    }

    @Test
    void updateCourseMapsCapacityExceeded() throws Exception {
        StubAdminService service = new StubAdminService();
        service.failure = new ServiceException("Capacity too low.", "CAPACITY_EXCEEDED");
        Response response = new UpdateCourseHandler(service).handle(
                Request.request(Operation.UPDATE_COURSE,
                        ProtocolKeys.COURSE_ID, 1,
                        ProtocolKeys.COURSE_NAME, "Data Structures",
                        ProtocolKeys.CAPACITY, 1,
                        ProtocolKeys.SCHEDULE, "Mon 10:00"),
                SESSION);

        assertFalse(response.success());
        assertEquals("CAPACITY_EXCEEDED", response.string("errorCode"));
    }

    @Test
    void deleteCoursePassesTheId() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new DeleteCourseHandler(service).handle(
                Request.request(Operation.DELETE_COURSE, ProtocolKeys.COURSE_ID, 1), SESSION);

        assertTrue(response.success());
        assertEquals(1, service.lastCourseId);
    }

    @Test
    void assignInstructorPassesNullToUnassign() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new AssignInstructorHandler(service).handle(
                Request.request(Operation.ASSIGN_INSTRUCTOR,
                        ProtocolKeys.COURSE_ID, 1,
                        ProtocolKeys.INSTRUCTOR_ID, null),
                SESSION);

        assertTrue(response.success());
        assertEquals(1, service.lastCourseId);
        assertNull(service.lastInstructorId);
    }

    @Test
    void registrationSummaryReturnsTheList() throws Exception {
        StubAdminService service = new StubAdminService();
        Response response = new GetRegistrationSummaryHandler(service)
                .handle(Request.of(Operation.GET_REGISTRATION_SUMMARY), SESSION);

        assertTrue(response.success());
        assertEquals(List.of(REGISTRATION),
                response.list(ProtocolKeys.REGISTRATION_SUMMARIES));
    }

    private static final class StubAdminService implements AdminService {

        private ServiceException failure;
        private Role lastRole;
        private int lastUserId = -1;
        private String lastUsername;
        private String lastPassword;
        private String lastFullName;
        private String lastEmail;
        private String lastDepartment;
        private Integer lastAcademicYear;
        private int lastCourseId = -1;
        private String lastCourseName;
        private Integer lastInstructorId;
        private int lastCapacity = -1;

        @Override
        public List<UserSummary> listUsers(Role role) throws ServiceException {
            failIfNeeded();
            lastRole = role;
            return List.of(SUMMARY);
        }

        @Override
        public List<Instructor> listInstructors(Role role) throws ServiceException {
            failIfNeeded();
            lastRole = role;
            return List.of(INSTRUCTOR);
        }

        @Override
        public UserSummary createUser(String username, String plainPassword, String fullName,
                                      String email, Role role, String department,
                                      Integer academicYear) throws ServiceException {
            failIfNeeded();
            lastUsername = username;
            lastPassword = plainPassword;
            lastFullName = fullName;
            lastEmail = email;
            lastRole = role;
            lastDepartment = department;
            lastAcademicYear = academicYear;
            return SUMMARY;
        }

        @Override
        public UserSummary updateUser(int userId, String fullName, String email,
                                      String department, Integer academicYear)
                throws ServiceException {
            failIfNeeded();
            lastUserId = userId;
            lastFullName = fullName;
            lastEmail = email;
            lastDepartment = department;
            lastAcademicYear = academicYear;
            return SUMMARY;
        }

        @Override
        public void deleteUser(int userId) throws ServiceException {
            failIfNeeded();
            lastUserId = userId;
        }

        @Override
        public Course createCourse(String courseName, String description, int capacity,
                                   Integer instructorId, String schedule)
                throws ServiceException {
            failIfNeeded();
            lastCourseName = courseName;
            lastCapacity = capacity;
            lastInstructorId = instructorId;
            return COURSE;
        }

        @Override
        public Course updateCourse(int courseId, String courseName, String description,
                                   int capacity, String schedule) throws ServiceException {
            failIfNeeded();
            lastCourseId = courseId;
            lastCourseName = courseName;
            lastCapacity = capacity;
            return COURSE;
        }

        @Override
        public void deleteCourse(int courseId) throws ServiceException {
            failIfNeeded();
            lastCourseId = courseId;
        }

        @Override
        public void assignInstructor(int courseId, Integer instructorId) throws ServiceException {
            failIfNeeded();
            lastCourseId = courseId;
            lastInstructorId = instructorId;
        }

        @Override
        public List<RegistrationSummary> registrationSummary() throws ServiceException {
            failIfNeeded();
            return List.of(REGISTRATION);
        }

        private void failIfNeeded() throws ServiceException {
            if (failure != null) {
                throw failure;
            }
        }
    }
}
