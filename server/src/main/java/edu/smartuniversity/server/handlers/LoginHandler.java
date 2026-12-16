package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AuthService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/**
 * Handles {@code LOGIN}: validates the two fields, asks {@link AuthService} to check the password
 * and start a session, then returns the token and the account summary expected by the client.
 */
public final class LoginHandler implements RequestHandler {

    private final AuthService authService;

    public LoginHandler(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public Response handle(Request request, Session session) {
        String username;
        String password;
        try {
            username = request.requiredString(ProtocolKeys.USERNAME);
            password = request.requiredString(ProtocolKeys.PASSWORD);
        } catch (IllegalArgumentException e) {
            return Response.error(
                    "Username and password are required.", Map.of("errorCode", "INVALID_REQUEST"));
        }

        try {
            Session newSession = authService.login(username, password);
            return Response.ok("Signed in.", Map.of(
                    ProtocolKeys.SESSION_TOKEN, newSession.token(),
                    ProtocolKeys.USER_SUMMARY, newSession.user()));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
