package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.EnrollmentService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/**
 * Handles {@code DROP_COURSE}. The student comes from the session; a client-sent
 * {@code studentId} is ignored.
 */
public final class DropCourseHandler implements RequestHandler {

    private final EnrollmentService enrollmentService;

    public DropCourseHandler(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @Override
    public Response handle(Request request, Session session) {
        int courseId;
        try {
            courseId = request.requiredInt(ProtocolKeys.COURSE_ID);
        } catch (IllegalArgumentException e) {
            return Response.error(
                    "Course id is required.", Map.of("errorCode", "INVALID_REQUEST"));
        }

        try {
            enrollmentService.dropCourse(session.userId(), courseId);
            return Response.ok("Course dropped.");
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
