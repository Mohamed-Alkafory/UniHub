package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.InstructorService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/**
 * Handles {@code GET_ASSIGNED_COURSES}. The instructor comes from the session; a client-sent
 * {@code instructorId} is ignored.
 */
public final class GetAssignedCoursesHandler implements RequestHandler {

    private final InstructorService instructorService;

    public GetAssignedCoursesHandler(InstructorService instructorService) {
        this.instructorService = instructorService;
    }

    @Override
    public Response handle(Request request, Session session) {
        try {
            return Response.ok("Courses loaded.", Map.of(
                    ProtocolKeys.COURSES,
                    instructorService.listAssignedCourses(session.userId())));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
