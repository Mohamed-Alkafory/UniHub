package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.GradeService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.models.Grade;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/**
 * Handles {@code UPDATE_GRADE}. The instructor comes from the session; a client-sent
 * {@code instructorId} is ignored.
 */
public final class UpdateGradeHandler implements RequestHandler {

    private final GradeService gradeService;

    public UpdateGradeHandler(GradeService gradeService) {
        this.gradeService = gradeService;
    }

    @Override
    public Response handle(Request request, Session session) {
        int enrollmentId;
        String grade;
        try {
            enrollmentId = request.requiredInt(ProtocolKeys.ENROLLMENT_ID);
            grade = request.requiredString(ProtocolKeys.GRADE);
        } catch (IllegalArgumentException e) {
            return Response.error(
                    "Enrollment id and grade are required.",
                    Map.of("errorCode", "INVALID_REQUEST"));
        }

        try {
            Grade saved = gradeService.saveGrade(
                    session.userId(), enrollmentId, grade, request.string(ProtocolKeys.REMARKS));
            return Response.ok("Grade saved.", Map.of(ProtocolKeys.GRADE, saved));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
