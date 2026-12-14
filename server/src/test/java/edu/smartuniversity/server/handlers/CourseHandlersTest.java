package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.CourseService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.models.CourseDetails;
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

class CourseHandlersTest {

    private static final CourseDetails COURSE =
            new CourseDetails(1, "Data Structures", "Lists", 30, 3, "Dr. Mona", "Mon 10:00", 12, 18);
    private static final Session SESSION = new Session("token",
            new UserSummary(5, "sara", "Sara Ali", "sara@uni.edu", Role.STUDENT));

    @Test
    void getCoursesReturnsTheListAndForwardsTheSearch() throws Exception {
        StubCourseService service = new StubCourseService();
        GetCoursesHandler handler = new GetCoursesHandler(service);

        Response response = handler.handle(
                Request.request(Operation.GET_COURSES, ProtocolKeys.SEARCH, "data"), SESSION);

        assertTrue(response.success());
        assertEquals(List.of(COURSE), response.list(ProtocolKeys.COURSES));
        assertEquals("data", service.lastSearch);
    }

    @Test
    void getCoursesWithoutSearchPassesNull() throws Exception {
        StubCourseService service = new StubCourseService();
        GetCoursesHandler handler = new GetCoursesHandler(service);

        handler.handle(Request.of(Operation.GET_COURSES), SESSION);

        assertNull(service.lastSearch);
    }

    @Test
    void getCourseDetailsReturnsTheReadModel() throws Exception {
        StubCourseService service = new StubCourseService();
        GetCourseDetailsHandler handler = new GetCourseDetailsHandler(service);

        Response response = handler.handle(
                Request.request(Operation.GET_COURSE_DETAILS, ProtocolKeys.COURSE_ID, 1), SESSION);

        assertTrue(response.success());
        assertEquals(COURSE, response.get(ProtocolKeys.COURSE_DETAILS));
    }

    @Test
    void getCourseDetailsWithoutIdIsAnInvalidRequest() throws Exception {
        GetCourseDetailsHandler handler = new GetCourseDetailsHandler(new StubCourseService());

        Response response = handler.handle(Request.of(Operation.GET_COURSE_DETAILS), SESSION);

        assertFalse(response.success());
        assertEquals("INVALID_REQUEST", response.string("errorCode"));
    }

    @Test
    void getCourseDetailsMapsNotFound() throws Exception {
        StubCourseService service = new StubCourseService();
        service.failure = new ServiceException("Course not found.", "NOT_FOUND");
        GetCourseDetailsHandler handler = new GetCourseDetailsHandler(service);

        Response response = handler.handle(
                Request.request(Operation.GET_COURSE_DETAILS, ProtocolKeys.COURSE_ID, 99), SESSION);

        assertFalse(response.success());
        assertEquals("NOT_FOUND", response.string("errorCode"));
    }

    private static final class StubCourseService implements CourseService {

        private ServiceException failure;
        private String lastSearch;

        @Override
        public List<CourseDetails> listCourses(String search) throws ServiceException {
            if (failure != null) {
                throw failure;
            }
            lastSearch = search;
            return List.of(COURSE);
        }

        @Override
        public CourseDetails getCourseDetails(int courseId) throws ServiceException {
            if (failure != null) {
                throw failure;
            }
            return COURSE;
        }
    }
}
