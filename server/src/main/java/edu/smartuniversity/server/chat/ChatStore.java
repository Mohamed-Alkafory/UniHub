package edu.smartuniversity.server.chat;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * In-memory store for the optional student/instructor chat.
 *
 * <p>Messages live only while the server is running; this keeps the bonus feature small and avoids
 * a schema change. Every worker thread may call it, so all access is synchronized on the instance.</p>
 */
public final class ChatStore {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("HH:mm");

    private record Message(int from, int to, String text, LocalDateTime at) {
    }

    private final List<Message> messages = new ArrayList<>();

    public synchronized void send(int from, int to, String text) {
        messages.add(new Message(from, to, text, LocalDateTime.now()));
    }

    /** Messages the user can see: everything they sent or received, oldest first. */
    public synchronized List<String> messagesFor(int userId) {
        List<String> result = new ArrayList<>();
        for (Message message : messages) {
            if (message.from() == userId || message.to() == userId) {
                result.add(message.at().format(STAMP) + " | "
                        + (message.from() == userId ? "to " + message.to() : "from " + message.from())
                        + " | " + message.text());
            }
        }
        return List.copyOf(result);
    }
}
