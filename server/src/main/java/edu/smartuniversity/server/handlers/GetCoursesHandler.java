package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.CourseService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/**
 * Handles {@code GET_COURSES}. The optional {@code search} is applied by the service to the
 * course name.
 */
public final class GetCoursesHandler implements RequestHandler {

    private final CourseService courseService;

    public GetCoursesHandler(CourseService courseService) {
        this.courseService = courseService;
    }

    @Override
    public Response handle(Request request, Session session) {
        try {
            return Response.ok("Courses loaded.", Map.of(
                    ProtocolKeys.COURSES,
                    courseService.listCourses(request.string(ProtocolKeys.SEARCH))));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
