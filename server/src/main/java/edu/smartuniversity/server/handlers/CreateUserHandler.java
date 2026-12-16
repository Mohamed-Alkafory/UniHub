package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/** Handles {@code CREATE_USER}; the plain password is passed to the service for hashing. */
public final class CreateUserHandler implements RequestHandler {

    private final AdminService adminService;

    public CreateUserHandler(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public Response handle(Request request, Session session) {
        String username;
        String password;
        String fullName;
        String email;
        Role role;
        Integer academicYear;
        try {
            username = request.requiredString(ProtocolKeys.USERNAME);
            password = request.requiredString(ProtocolKeys.PASSWORD);
            fullName = request.requiredString(ProtocolKeys.FULL_NAME);
            email = request.requiredString(ProtocolKeys.EMAIL);
            role = GetUsersHandler.parseRole(request.get(ProtocolKeys.ROLE));
            academicYear = request.optionalInt(ProtocolKeys.ACADEMIC_YEAR);
        } catch (IllegalArgumentException e) {
            return Response.error(
                    "Username, password, full name, email and role are required.",
                    Map.of("errorCode", "INVALID_REQUEST"));
        }

        try {
            return Response.ok("User created.", Map.of(
                    ProtocolKeys.USER_SUMMARY,
                    adminService.createUser(username, password, fullName, email, role,
                            request.string(ProtocolKeys.DEPARTMENT), academicYear)));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
