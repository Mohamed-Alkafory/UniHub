package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.notifications.NotificationStore;
import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/** Handles {@code GET_NOTIFICATIONS}: the newest notifications for the signed-in user. */
public final class GetNotificationsHandler implements RequestHandler {

    private final NotificationStore notifications;

    public GetNotificationsHandler(NotificationStore notifications) {
        this.notifications = notifications;
    }

    @Override
    public Response handle(Request request, Session session) {
        return Response.ok("Notifications loaded.", Map.of(
                ProtocolKeys.NOTIFICATIONS, notifications.forUser(session.userId())));
    }
}
