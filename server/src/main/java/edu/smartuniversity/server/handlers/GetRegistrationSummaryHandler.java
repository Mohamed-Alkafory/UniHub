package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/** Handles {@code GET_REGISTRATION_SUMMARY}. */
public final class GetRegistrationSummaryHandler implements RequestHandler {

    private final AdminService adminService;

    public GetRegistrationSummaryHandler(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public Response handle(Request request, Session session) {
        try {
            return Response.ok("Registration summary loaded.", Map.of(
                    ProtocolKeys.REGISTRATION_SUMMARIES,
                    adminService.registrationSummary()));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
