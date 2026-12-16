package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/** Handles {@code UPDATE_COURSE}; capacity is checked against active enrollments by the service. */
public final class UpdateCourseHandler implements RequestHandler {

    private final AdminService adminService;

    public UpdateCourseHandler(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public Response handle(Request request, Session session) {
        int courseId;
        String courseName;
        int capacity;
        String schedule;
        try {
            courseId = request.requiredInt(ProtocolKeys.COURSE_ID);
            courseName = request.requiredString(ProtocolKeys.COURSE_NAME);
            capacity = request.requiredInt(ProtocolKeys.CAPACITY);
            schedule = request.requiredString(ProtocolKeys.SCHEDULE);
        } catch (IllegalArgumentException e) {
            return Response.error(
                    "Course id, name, capacity and schedule are required.",
                    Map.of("errorCode", "INVALID_REQUEST"));
        }

        try {
            return Response.ok("Course updated.", Map.of(
                    ProtocolKeys.COURSE,
                    adminService.updateCourse(courseId, courseName,
                            request.string(ProtocolKeys.DESCRIPTION), capacity, schedule)));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
