package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Locale;
import java.util.Map;

/** Handles {@code GET_USERS}, with an optional {@code role} filter. */
public final class GetUsersHandler implements RequestHandler {

    private final AdminService adminService;

    public GetUsersHandler(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public Response handle(Request request, Session session) {
        Role role;
        try {
            role = parseRole(request.get(ProtocolKeys.ROLE));
        } catch (IllegalArgumentException e) {
            return Response.error(
                    "Unknown role.", Map.of("errorCode", "INVALID_REQUEST"));
        }

        try {
            return Response.ok("Users loaded.", Map.of(
                    ProtocolKeys.USERS, adminService.listUsers(role),
                    ProtocolKeys.INSTRUCTORS, adminService.listInstructors(role)));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }

    static Role parseRole(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Role role) {
            return role;
        }
        return Role.valueOf(value.toString().trim().toUpperCase(Locale.ROOT));
    }
}
