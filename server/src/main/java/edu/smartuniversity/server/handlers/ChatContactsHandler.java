package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.List;
import java.util.Map;

/**
 * Handles {@code GET_CHAT_CONTACTS}: the accounts this user may message, so the chat screen can
 * offer a list instead of asking for a numeric user id. A student gets the instructors, an
 * instructor gets the students.
 */
public final class ChatContactsHandler implements RequestHandler {

    private final AdminService adminService;

    public ChatContactsHandler(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public Response handle(Request request, Session session) {
        Role wanted = session.role() == Role.STUDENT ? Role.INSTRUCTOR : Role.STUDENT;
        try {
            List<UserSummary> contacts = adminService.listUsers(wanted);
            return Response.ok("Contacts loaded.", Map.of(ProtocolKeys.CONTACTS, contacts));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", "INVALID_REQUEST"));
        }
    }
}
