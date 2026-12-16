package edu.smartuniversity.server.audit;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * In-memory audit trail of operations, for the optional "audit log" bonus feature.
 *
 * <p>Every dispatched request is recorded, newest first, capped at {@value #MAX} entries so the
 * memory footprint stays bounded. A production system would write this to a table or a log sink.</p>
 */
public final class AuditLog {

    private static final int MAX = 200;
    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final AuditLog INSTANCE = new AuditLog();

    private final Deque<String> entries = new ArrayDeque<>();

    private AuditLog() {
    }

    public static AuditLog get() {
        return INSTANCE;
    }

    public synchronized void record(String username, String operation, boolean success) {
        entries.addFirst(LocalDateTime.now().format(STAMP) + " | " + username + " | "
                + operation + " | " + (success ? "OK" : "FAILED"));
        while (entries.size() > MAX) {
            entries.removeLast();
        }
    }

    public synchronized List<String> entries() {
        return List.copyOf(entries);
    }

    /** Visible for tests. */
    public synchronized void clear() {
        entries.clear();
    }
}
