package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/** Handles {@code ASSIGN_INSTRUCTOR}; a {@code null} instructor id unassigns the course. */
public final class AssignInstructorHandler implements RequestHandler {

    private final AdminService adminService;

    public AssignInstructorHandler(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public Response handle(Request request, Session session) {
        int courseId;
        Integer instructorId;
        try {
            courseId = request.requiredInt(ProtocolKeys.COURSE_ID);
            instructorId = request.optionalInt(ProtocolKeys.INSTRUCTOR_ID);
        } catch (IllegalArgumentException e) {
            return Response.error(
                    "Course id is required.", Map.of("errorCode", "INVALID_REQUEST"));
        }

        try {
            adminService.assignInstructor(courseId, instructorId);
            return Response.ok("Instructor assigned.");
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
