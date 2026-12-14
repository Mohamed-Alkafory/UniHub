package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.EnrollmentService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnrollmentHandlersTest {

    private static final Enrollment ENROLLMENT =
            new Enrollment(50, 11, 1, LocalDate.of(2026, 9, 1), EnrollmentStatus.ENROLLED);
    private static final CourseDetails COURSE =
            new CourseDetails(1, "Data Structures", "Lists", 30, 3, "Dr. Mona", "Mon 10:00", 12, 18);
    private static final Session SESSION = new Session("token",
            new UserSummary(5, "sara", "Sara Ali", "sara@uni.edu", Role.STUDENT));

    @Test
    void registerCourseUsesTheSessionUserAndIgnoresStudentId() throws Exception {
        StubEnrollmentService service = new StubEnrollmentService();
        RegisterCourseHandler handler = new RegisterCourseHandler(service);

        Response response = handler.handle(Request.request(
                Operation.REGISTER_COURSE,
                ProtocolKeys.STUDENT_ID, 999,
                ProtocolKeys.COURSE_ID, 1), SESSION);

        assertTrue(response.success());
        assertEquals(5, service.lastUserId);
        assertEquals(1, service.lastCourseId);
        assertEquals(50, response.integer(ProtocolKeys.ENROLLMENT_ID));
        assertEquals(EnrollmentStatus.ENROLLED, response.get(ProtocolKeys.STATUS));
    }

    @Test
    void registerCourseWithoutIdIsAnInvalidRequest() throws Exception {
        StubEnrollmentService service = new StubEnrollmentService();
        RegisterCourseHandler handler = new RegisterCourseHandler(service);

        Response response = handler.handle(Request.of(Operation.REGISTER_COURSE), SESSION);

        assertFalse(response.success());
        assertEquals("INVALID_REQUEST", response.string("errorCode"));
        assertEquals(-1, service.lastUserId);
    }

    @Test
    void registerCourseMapsAlreadyRegistered() throws Exception {
        StubEnrollmentService service = new StubEnrollmentService();
        service.failure = new ServiceException(
                "You are already registered in this course.", "ALREADY_REGISTERED");
        RegisterCourseHandler handler = new RegisterCourseHandler(service);

        Response response = handler.handle(
                Request.request(Operation.REGISTER_COURSE, ProtocolKeys.COURSE_ID, 1), SESSION);

        assertFalse(response.success());
        assertEquals("ALREADY_REGISTERED", response.string("errorCode"));
    }

    @Test
    void dropCourseUsesTheSessionUserAndReturnsNoData() throws Exception {
        StubEnrollmentService service = new StubEnrollmentService();
        DropCourseHandler handler = new DropCourseHandler(service);

        Response response = handler.handle(Request.request(
                Operation.DROP_COURSE,
                ProtocolKeys.STUDENT_ID, 999,
                ProtocolKeys.COURSE_ID, 1), SESSION);

        assertTrue(response.success());
        assertEquals(5, service.lastUserId);
        assertEquals(1, service.lastCourseId);
        assertTrue(response.data().isEmpty());
    }

    @Test
    void dropCourseWithoutIdIsAnInvalidRequest() throws Exception {
        DropCourseHandler handler = new DropCourseHandler(new StubEnrollmentService());

        Response response = handler.handle(Request.of(Operation.DROP_COURSE), SESSION);

        assertFalse(response.success());
        assertEquals("INVALID_REQUEST", response.string("errorCode"));
    }

    @Test
    void dropCourseMapsNotRegistered() throws Exception {
        StubEnrollmentService service = new StubEnrollmentService();
        service.failure = new ServiceException(
                "You are not registered in this course.", "NOT_REGISTERED");
        DropCourseHandler handler = new DropCourseHandler(service);

        Response response = handler.handle(
                Request.request(Operation.DROP_COURSE, ProtocolKeys.COURSE_ID, 1), SESSION);

        assertFalse(response.success());
        assertEquals("NOT_REGISTERED", response.string("errorCode"));
    }

    @Test
    void getMyCoursesUsesTheSessionUser() throws Exception {
        StubEnrollmentService service = new StubEnrollmentService();
        GetMyCoursesHandler handler = new GetMyCoursesHandler(service);

        Response response = handler.handle(Request.of(Operation.GET_MY_COURSES), SESSION);

        assertTrue(response.success());
        assertEquals(5, service.lastUserId);
        assertEquals(List.of(COURSE), response.list(ProtocolKeys.COURSES));
    }

    private static final class StubEnrollmentService implements EnrollmentService {

        private ServiceException failure;
        private int lastUserId = -1;
        private int lastCourseId = -1;

        @Override
        public Enrollment registerCourse(int userId, int courseId) throws ServiceException {
            if (failure != null) {
                throw failure;
            }
            lastUserId = userId;
            lastCourseId = courseId;
            return ENROLLMENT;
        }

        @Override
        public void dropCourse(int userId, int courseId) throws ServiceException {
            if (failure != null) {
                throw failure;
            }
            lastUserId = userId;
            lastCourseId = courseId;
        }

        @Override
        public List<CourseDetails> listRegisteredCourses(int userId) throws ServiceException {
            if (failure != null) {
                throw failure;
            }
            lastUserId = userId;
            return List.of(COURSE);
        }
    }
}
