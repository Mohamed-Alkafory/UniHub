package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.InstructorService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/**
 * Handles {@code GET_CLASS_LIST}. The instructor comes from the session; a client-sent
 * {@code instructorId} is ignored.
 */
public final class GetClassListHandler implements RequestHandler {

    private final InstructorService instructorService;

    public GetClassListHandler(InstructorService instructorService) {
        this.instructorService = instructorService;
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
            return Response.ok("Class list loaded.", Map.of(
                    ProtocolKeys.ENROLLED_STUDENTS,
                    instructorService.listClassList(session.userId(), courseId)));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
