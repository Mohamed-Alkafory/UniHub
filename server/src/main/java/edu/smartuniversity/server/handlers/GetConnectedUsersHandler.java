package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.security.SessionStore;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.List;
import java.util.Map;

/**
 * Handles {@code GET_CONNECTED_USERS}: the optional advanced feature that displays the users who
 * are signed in right now. Administrator only; the dispatcher enforces the role.
 *
 * <p>The response reuses the {@code users} key with the same {@link UserSummary} list the account
 * management screen already reads, so no new wire type is needed.</p>
 */
public final class GetConnectedUsersHandler implements RequestHandler {

    private final SessionStore sessions;

    public GetConnectedUsersHandler(SessionStore sessions) {
        this.sessions = sessions;
    }

    @Override
    public Response handle(Request request, Session session) {
        List<UserSummary> connected = sessions.connectedUsers();
        return Response.ok("Connected users loaded.", Map.of(ProtocolKeys.USERS, connected));
    }
}
