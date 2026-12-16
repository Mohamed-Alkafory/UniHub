package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.CourseService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/**
 * Handles {@code GET_COURSE_DETAILS}: one course with instructor, schedule and seats.
 */
public final class GetCourseDetailsHandler implements RequestHandler {

    private final CourseService courseService;

    public GetCourseDetailsHandler(CourseService courseService) {
        this.courseService = courseService;
    }

    @Override
    public Response handle(Request request, Session session) {
        int courseId;
        try {
            courseId = request.requiredInt(ProtocolKeys.COURSE_ID);
        } catch (IllegalArgumentException e) {
            return Response.error("Course id is required.", Map.of("errorCode", "INVALID_REQUEST"));
        }

        try {
            return Response.ok("Course loaded.", Map.of(
                    ProtocolKeys.COURSE_DETAILS,
                    courseService.getCourseDetails(courseId)));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
