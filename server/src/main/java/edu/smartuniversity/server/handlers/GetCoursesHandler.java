package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.services.AuthServiceImpl;
import edu.smartuniversity.server.services.CourseService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.HashMap;
import java.util.Map;

public final class GetCoursesHandler implements RequestHandler {

    private final AuthServiceImpl authService;
    private final CourseService courseService;

    public GetCoursesHandler(AuthServiceImpl authService, CourseService courseService) {
        this.authService = authService;
        this.courseService = courseService;
    }

    @Override
    public Response handle(Request request) {
        try {
            String token = request.string(ProtocolKeys.SESSION_TOKEN);
            if (token == null || token.isBlank()) {
                return Response.error("Missing session token", errorData("NOT_AUTHENTICATED"));
            }
            authService.requireSession(token);

            var courses = courseService.listCourses();
            Map<String, Object> data = new HashMap<>();
            data.put(ProtocolKeys.COURSES, courses);
            return Response.ok("Courses loaded", data);
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), errorData(e.getErrorCode()));
        } catch (Exception e) {
            return Response.error("Internal server error");
        }
    }

    private Map<String, Object> errorData(String code) {
        Map<String, Object> d = new HashMap<>();
        d.put("errorCode", code);
        return d;
    }
}
