package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/**
 * Handles {@code UPDATE_USER}. Role, username and password are not part of this operation; the
 * service keeps them unchanged.
 */
public final class UpdateUserHandler implements RequestHandler {

    private final AdminService adminService;

    public UpdateUserHandler(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public Response handle(Request request, Session session) {
        int userId;
        String fullName;
        String email;
        Integer academicYear;
        try {
            userId = request.requiredInt(ProtocolKeys.USER_ID);
            fullName = request.requiredString(ProtocolKeys.FULL_NAME);
            email = request.requiredString(ProtocolKeys.EMAIL);
            academicYear = request.optionalInt(ProtocolKeys.ACADEMIC_YEAR);
        } catch (IllegalArgumentException e) {
            return Response.error(
                    "User id, full name and email are required.",
                    Map.of("errorCode", "INVALID_REQUEST"));
        }

        try {
            return Response.ok("User updated.", Map.of(
                    ProtocolKeys.USER_SUMMARY,
                    adminService.updateUser(userId, fullName, email,
                            request.string(ProtocolKeys.DEPARTMENT), academicYear)));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
