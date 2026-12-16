package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/** Handles {@code DELETE_USER}; related rows are removed by the schema's cascades. */
public final class DeleteUserHandler implements RequestHandler {

    private final AdminService adminService;

    public DeleteUserHandler(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public Response handle(Request request, Session session) {
        int userId;
        try {
            userId = request.requiredInt(ProtocolKeys.USER_ID);
        } catch (IllegalArgumentException e) {
            return Response.error(
                    "User id is required.", Map.of("errorCode", "INVALID_REQUEST"));
        }

        try {
            adminService.deleteUser(userId);
            return Response.ok("User deleted.");
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
