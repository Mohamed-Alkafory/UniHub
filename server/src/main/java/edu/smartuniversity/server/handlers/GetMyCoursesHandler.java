package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.EnrollmentService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/**
 * Handles {@code GET_MY_COURSES}. The student comes from the session; a client-sent
 * {@code studentId} is ignored.
 */
public final class GetMyCoursesHandler implements RequestHandler {

    private final EnrollmentService enrollmentService;

    public GetMyCoursesHandler(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @Override
    public Response handle(Request request, Session session) {
        try {
            return Response.ok("Courses loaded.", Map.of(
                    ProtocolKeys.COURSES,
                    enrollmentService.listRegisteredCourses(session.userId())));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
