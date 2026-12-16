package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/** Handles {@code CREATE_COURSE}. */
public final class CreateCourseHandler implements RequestHandler {

    private final AdminService adminService;

    public CreateCourseHandler(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public Response handle(Request request, Session session) {
        String courseName;
        int capacity;
        String schedule;
        Integer instructorId;
        try {
            courseName = request.requiredString(ProtocolKeys.COURSE_NAME);
            capacity = request.requiredInt(ProtocolKeys.CAPACITY);
            schedule = request.requiredString(ProtocolKeys.SCHEDULE);
            instructorId = request.optionalInt(ProtocolKeys.INSTRUCTOR_ID);
        } catch (IllegalArgumentException e) {
            return Response.error(
                    "Course name, capacity and schedule are required.",
                    Map.of("errorCode", "INVALID_REQUEST"));
        }

        try {
            return Response.ok("Course created.", Map.of(
                    ProtocolKeys.COURSE,
                    adminService.createCourse(courseName, request.string(ProtocolKeys.DESCRIPTION),
                            capacity, instructorId, schedule)));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
