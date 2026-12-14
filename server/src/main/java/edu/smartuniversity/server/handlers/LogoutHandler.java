package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AuthService;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

/**
 * Handles {@code LOGOUT}: deletes the token so it cannot be used again.
 *
 * <p>The dispatcher lets {@code LOGOUT} through even when the token is unknown, because
 * {@code docs/protocol.md} says unknown tokens are ignored. Signing out twice is harmless.</p>
 */
public final class LogoutHandler implements RequestHandler {

    private final AuthService authService;

    public LogoutHandler(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public Response handle(Request request, Session session) {
        String token = session != null ? session.token() : request.string(ProtocolKeys.SESSION_TOKEN);
        authService.logout(token);
        return Response.ok("Signed out.");
    }
}
