package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.chat.ChatStore;
import edu.smartuniversity.server.notifications.NotificationStore;
import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/** Handles {@code SEND_MESSAGE}: the optional student/instructor chat. */
public final class SendMessageHandler implements RequestHandler {

    private final ChatStore chat;
    private final NotificationStore notifications;

    public SendMessageHandler(ChatStore chat, NotificationStore notifications) {
        this.chat = chat;
        this.notifications = notifications;
    }

    @Override
    public Response handle(Request request, Session session) {
        Integer recipient = asInteger(request.parameters().get(ProtocolKeys.RECIPIENT_USER_ID));
        String text = request.string(ProtocolKeys.TEXT);

        if (recipient == null) {
            return Response.error("Choose who the message is for.",
                    Map.of("errorCode", "VALIDATION_ERROR"));
        }
        if (text == null || text.isBlank()) {
            return Response.error("Type a message.",
                    Map.of("errorCode", "VALIDATION_ERROR"));
        }
        if (recipient == session.userId()) {
            return Response.error("You cannot send a message to yourself.",
                    Map.of("errorCode", "VALIDATION_ERROR"));
        }

        chat.send(session.userId(), recipient, text.trim());
        notifications.add(recipient, "New message from " + session.user().username());
        return Response.ok("Message sent.");
    }

    private static Integer asInteger(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
