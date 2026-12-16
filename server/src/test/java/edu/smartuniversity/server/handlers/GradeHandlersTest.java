package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.GradeService;
import edu.smartuniversity.server.services.InstructorService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.EnrolledStudent;
import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Grade;
import edu.smartuniversity.shared.models.GradeRecord;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

class GradeHandlersTest {

    private static final GradeRecord RECORD =
            new GradeRecord(100, 1, "Data Structures", "A", "Excellent");
    private static final CourseDetails COURSE =
            new CourseDetails(1, "Data Structures", "Lists", 30, 3, "Dr. Mona", "Mon 10:00", 2, 28);
    private static final EnrolledStudent STUDENT = new EnrolledStudent(
            11, "Sara Ali", "CS", 2, 100, EnrollmentStatus.ENROLLED, "A", "Excellent");
    private static final Grade GRADE = new Grade(1, 100, "A", "Excellent");
    private static final Session STUDENT_SESSION = new Session("token",
            new UserSummary(5, "sara", "Sara Ali", "sara@uni.edu", Role.STUDENT));
    private static final Session INSTRUCTOR_SESSION = new Session("token",
            new UserSummary(7, "mona", "Dr. Mona", "mona@uni.edu", Role.INSTRUCTOR));

    @Test
    void viewGradesUsesTheSessionUser() throws Exception {
        StubService service = new StubService();
        Response response = new ViewGradesHandler(service)
                .handle(Request.of(Operation.VIEW_GRADES), STUDENT_SESSION);

        assertTrue(response.success());
        assertEquals(5, service.lastUserId);
        assertEquals(List.of(RECORD), response.list(ProtocolKeys.GRADE_RECORDS));
    }

    @Test
    void viewGradesMapsNotFound() throws Exception {
        StubService service = new StubService();
        service.failure = new ServiceException("Student not found.", "NOT_FOUND");
        Response response = new ViewGradesHandler(service)
                .handle(Request.of(Operation.VIEW_GRADES), STUDENT_SESSION);

        assertFalse(response.success());
        assertEquals("NOT_FOUND", response.string("errorCode"));
    }

    @Test
    void assignedCoursesUseTheSessionUserAndIgnoreInstructorId() throws Exception {
        StubService service = new StubService();
        Response response = new GetAssignedCoursesHandler(service).handle(
                Request.request(Operation.GET_ASSIGNED_COURSES,
                        ProtocolKeys.INSTRUCTOR_ID, 999),
                INSTRUCTOR_SESSION);

        assertTrue(response.success());
        assertEquals(7, service.lastUserId);
        assertEquals(List.of(COURSE), response.list(ProtocolKeys.COURSES));
    }

    @Test
    void classListUsesTheSessionUserAndIgnoreInstructorId() throws Exception {
        StubService service = new StubService();
        Response response = new GetClassListHandler(service).handle(
                Request.request(Operation.GET_CLASS_LIST,
                        ProtocolKeys.INSTRUCTOR_ID, 999,
                        ProtocolKeys.COURSE_ID, 1),
                INSTRUCTOR_SESSION);

        assertTrue(response.success());
        assertEquals(7, service.lastUserId);
        assertEquals(1, service.lastCourseId);
        assertEquals(List.of(STUDENT), response.list(ProtocolKeys.ENROLLED_STUDENTS));
    }

    @Test
    void classListWithoutCourseIdIsAnInvalidRequest() throws Exception {
        StubService service = new StubService();
        Response response = new GetClassListHandler(service)
                .handle(Request.of(Operation.GET_CLASS_LIST), INSTRUCTOR_SESSION);

        assertFalse(response.success());
        assertEquals("INVALID_REQUEST", response.string("errorCode"));
        assertEquals(-1, service.lastUserId);
    }

    @Test
    void classListMapsForbidden() throws Exception {
        StubService service = new StubService();
        service.failure = new ServiceException("That course is not assigned to you.", "FORBIDDEN");
        Response response = new GetClassListHandler(service).handle(
                Request.request(Operation.GET_CLASS_LIST, ProtocolKeys.COURSE_ID, 2),
                INSTRUCTOR_SESSION);

        assertFalse(response.success());
        assertEquals("FORBIDDEN", response.string("errorCode"));
    }

    @Test
    void courseEnrollmentReturnsDetailsAndStudents() throws Exception {
        StubService service = new StubService();
        Response response = new GetCourseEnrollmentHandler(service).handle(
                Request.request(Operation.GET_COURSE_ENROLLMENT, ProtocolKeys.COURSE_ID, 1),
                INSTRUCTOR_SESSION);

        assertTrue(response.success());
        assertEquals(7, service.lastUserId);
        assertEquals(COURSE, response.get(ProtocolKeys.COURSE_DETAILS));
        assertEquals(List.of(STUDENT), response.list(ProtocolKeys.ENROLLED_STUDENTS));
    }

    @Test
    void courseEnrollmentWithoutCourseIdIsAnInvalidRequest() throws Exception {
        Response response = new GetCourseEnrollmentHandler(new StubService())
                .handle(Request.of(Operation.GET_COURSE_ENROLLMENT), INSTRUCTOR_SESSION);

        assertFalse(response.success());
        assertEquals("INVALID_REQUEST", response.string("errorCode"));
    }

    @Test
    void updateGradeUsesTheSessionUserAndReturnsTheSavedGrade() throws Exception {
        StubService service = new StubService();
        Response response = new UpdateGradeHandler(service).handle(
                Request.request(Operation.UPDATE_GRADE,
                        ProtocolKeys.INSTRUCTOR_ID, 999,
                        ProtocolKeys.ENROLLMENT_ID, 100,
                        ProtocolKeys.GRADE, "A",
                        ProtocolKeys.REMARKS, "Excellent"),
                INSTRUCTOR_SESSION);

        assertTrue(response.success());
        assertEquals(7, service.lastUserId);
        assertEquals(100, service.lastEnrollmentId);
        assertEquals("A", service.lastGrade);
        assertEquals("Excellent", service.lastRemarks);
        assertEquals(GRADE, response.get(ProtocolKeys.GRADE));
    }

    @Test
    void updateGradeWithoutAGradeIsAnInvalidRequest() throws Exception {
        StubService service = new StubService();
        Response response = new UpdateGradeHandler(service).handle(
                Request.request(Operation.UPDATE_GRADE, ProtocolKeys.ENROLLMENT_ID, 100),
                INSTRUCTOR_SESSION);

        assertFalse(response.success());
        assertEquals("INVALID_REQUEST", response.string("errorCode"));
        assertEquals(-1, service.lastUserId);
    }

    @Test
    void updateGradeMapsInvalidGrade() throws Exception {
        StubService service = new StubService();
        service.failure = new ServiceException("Use a valid grade.", "INVALID_GRADE");
        Response response = new UpdateGradeHandler(service).handle(
                Request.request(Operation.UPDATE_GRADE,
                        ProtocolKeys.ENROLLMENT_ID, 100,
                        ProtocolKeys.GRADE, "Z"),
                INSTRUCTOR_SESSION);

        assertFalse(response.success());
        assertEquals("INVALID_GRADE", response.string("errorCode"));
    }

    @Test
    void updateGradeMapsDroppedEnrollment() throws Exception {
        StubService service = new StubService();
        service.failure = new ServiceException("That enrollment was dropped.", "NOT_REGISTERED");
        Response response = new UpdateGradeHandler(service).handle(
                Request.request(Operation.UPDATE_GRADE,
                        ProtocolKeys.ENROLLMENT_ID, 102,
                        ProtocolKeys.GRADE, "A"),
                INSTRUCTOR_SESSION);

        assertFalse(response.success());
        assertEquals("NOT_REGISTERED", response.string("errorCode"));
    }

    private static final class StubService implements GradeService, InstructorService {

        private ServiceException failure;
        private int lastUserId = -1;
        private int lastCourseId = -1;
        private int lastEnrollmentId = -1;
        private String lastGrade;
        private String lastRemarks;

        @Override
        public List<GradeRecord> listStudentGrades(int userId) throws ServiceException {
            failIfNeeded();
            lastUserId = userId;
            return List.of(RECORD);
        }

        @Override
        public Grade saveGrade(int userId, int enrollmentId, String grade, String remarks)
                throws ServiceException {
            failIfNeeded();
            lastUserId = userId;
            lastEnrollmentId = enrollmentId;
            lastGrade = grade;
            lastRemarks = remarks;
            return GRADE;
        }

        @Override
        public List<CourseDetails> listAssignedCourses(int userId) throws ServiceException {
            failIfNeeded();
            lastUserId = userId;
            return List.of(COURSE);
        }

        @Override
        public List<EnrolledStudent> listClassList(int userId, int courseId)
                throws ServiceException {
            failIfNeeded();
            lastUserId = userId;
            lastCourseId = courseId;
            return List.of(STUDENT);
        }

        @Override
        public CourseEnrollment getCourseEnrollment(int userId, int courseId)
                throws ServiceException {
            failIfNeeded();
            lastUserId = userId;
            lastCourseId = courseId;
            return new CourseEnrollment(COURSE, List.of(STUDENT));
        }

        private void failIfNeeded() throws ServiceException {
            if (failure != null) {
                throw failure;
            }
        }
    }
}
