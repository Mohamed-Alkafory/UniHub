package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.chat.ChatStore;
import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/** Handles {@code GET_MESSAGES}: the messages this user sent or received. */
public final class GetMessagesHandler implements RequestHandler {

    private final ChatStore chat;

    public GetMessagesHandler(ChatStore chat) {
        this.chat = chat;
    }

    @Override
    public Response handle(Request request, Session session) {
        return Response.ok("Messages loaded.", Map.of(
                ProtocolKeys.MESSAGES, chat.messagesFor(session.userId())));
    }
}
