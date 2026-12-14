package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.GradeService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/**
 * Handles {@code VIEW_GRADES}. The student comes from the session; a client-sent
 * {@code studentId} is ignored.
 */
public final class ViewGradesHandler implements RequestHandler {

    private final GradeService gradeService;

    public ViewGradesHandler(GradeService gradeService) {
        this.gradeService = gradeService;
    }

    @Override
    public Response handle(Request request, Session session) {
        try {
            return Response.ok("Grades loaded.", Map.of(
                    ProtocolKeys.GRADE_RECORDS,
                    gradeService.listStudentGrades(session.userId())));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
