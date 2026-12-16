package edu.smartuniversity.server.notifications;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * In-memory notifications for the optional "notifications" bonus feature.
 *
 * <p>Kept in memory so no schema change is needed; notifications are lost when the server stops.</p>
 */
public final class NotificationStore {

    private static final int MAX_PER_USER = 50;
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("HH:mm");

    private final ConcurrentMap<Integer, List<String>> byUser = new ConcurrentHashMap<>();

    public void add(int userId, String text) {
        String line = LocalDateTime.now().format(STAMP) + " | " + text;
        byUser.compute(userId, (key, existing) -> {
            List<String> list = existing == null ? new ArrayList<>() : existing;
            list.add(0, line);
            while (list.size() > MAX_PER_USER) {
                list.remove(list.size() - 1);
            }
            return list;
        });
    }

    public List<String> forUser(int userId) {
        List<String> list = byUser.get(userId);
        return list == null ? List.of() : List.copyOf(list);
    }
}
