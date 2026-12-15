package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.UserSummary;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple in-memory session store.
 * Maps token -> session info. Not persistent; cleared on server restart.
 */
public final class SessionManager {

    public static final class Session {
        private final String token;
        private final int userId;
        private final UserSummary userSummary;
        private final Instant createdAt;

        public Session(String token, int userId, UserSummary userSummary, Instant createdAt) {
            this.token = token;
            this.userId = userId;
            this.userSummary = userSummary;
            this.createdAt = createdAt;
        }

        public String token() {
            return token;
        }

        public int userId() {
            return userId;
        }

        public UserSummary userSummary() {
            return userSummary;
        }

        public Instant createdAt() {
            return createdAt;
        }
    }

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public String createSession(int userId, UserSummary userSummary) {
        Objects.requireNonNull(userSummary, "userSummary");
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Session s = new Session(token, userId, userSummary, Instant.now());
        sessions.put(token, s);
        return token;
    }

    public Optional<Session> getSession(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(sessions.get(token));
    }

    public void invalidate(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }
}
