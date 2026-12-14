package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/** Handles {@code DELETE_COURSE}; enrollments and grades are removed by the schema's cascades. */
public final class DeleteCourseHandler implements RequestHandler {

    private final AdminService adminService;

    public DeleteCourseHandler(AdminService adminService) {
        this.adminService = adminService;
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
            adminService.deleteCourse(courseId);
            return Response.ok("Course deleted.");
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
