package edu.smartuniversity.server.security;

import edu.smartuniversity.shared.models.User;
import edu.smartuniversity.shared.models.UserSummary;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * In-memory store of the sessions of all connected users.
 *
 * <p>Several worker threads read and write this map at the same time (one thread per client
 * connection), so it uses {@link ConcurrentHashMap}. Sessions live until the user logs out or the
 * server stops; there is no expiry.</p>
 */
public final class SessionStore {

    private final ConcurrentMap<String, Session> sessions = new ConcurrentHashMap<>();

    /**
     * Starts a session for an authenticated user and returns it, including the new token.
     */
    public Session create(User user) {
        Objects.requireNonNull(user, "user");
        String token = UUID.randomUUID().toString();
        UserSummary summary = new UserSummary(
                user.userId(), user.username(), user.fullName(), user.email(), user.role());
        Session session = new Session(token, summary);
        sessions.put(token, session);
        return session;
    }

    /** Returns the session for a token, or empty when the token is missing or unknown. */
    public Optional<Session> find(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(sessions.get(token));
    }

    /** Removes a session. Unknown tokens are ignored, so logging out twice is safe. */
    public void remove(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    /** Removes every live session that belongs to an account, e.g. after the account is deleted. */
    public void removeByUserId(int userId) {
        sessions.entrySet().removeIf(entry -> entry.getValue().userId() == userId);
    }

    /**
     * Returns the accounts that are signed in right now, one entry per account even when the same
     * user opened several sessions. Used by the optional "connected users" administrator feature.
     */
    public List<UserSummary> connectedUsers() {
        Map<Integer, UserSummary> byUser = new LinkedHashMap<>();
        for (Session session : sessions.values()) {
            byUser.putIfAbsent(session.userId(), session.user());
        }
        return List.copyOf(byUser.values());
    }

    /** Visible for tests: number of active sessions. */
    public int size() {
        return sessions.size();
    }
}
