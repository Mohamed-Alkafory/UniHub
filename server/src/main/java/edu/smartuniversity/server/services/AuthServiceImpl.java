package edu.smartuniversity.server.services;

import edu.smartuniversity.server.dao.UserDao;
import edu.smartuniversity.server.security.PasswordHasher;
import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.security.SessionStore;
import edu.smartuniversity.shared.models.User;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Default authentication: look the account up with {@link UserDao}, compare the password with
 * {@link PasswordHasher}, then start a session in {@link SessionStore}.
 */
public final class AuthServiceImpl implements AuthService {

    /** Same message for an unknown user and a wrong password, so the client learns nothing. */
    private static final String BAD_CREDENTIALS = "Invalid username or password.";

    private final UserDao userDao;
    private final ConnectionProvider connections;
    private final SessionStore sessions;

    public AuthServiceImpl(UserDao userDao, ConnectionProvider connections, SessionStore sessions) {
        this.userDao = userDao;
        this.connections = connections;
        this.sessions = sessions;
    }

    @Override
    public Session login(String username, String password) throws ServiceException {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new ServiceException(
                    "Username and password are required.", "INVALID_REQUEST");
        }

        User user;
        try (Connection connection = connections.open()) {
            user = userDao.findByUsername(connection, username)
                    .orElseThrow(() -> new ServiceException(BAD_CREDENTIALS, "INVALID_CREDENTIALS"));
        } catch (SQLException e) {
            // Database problems are not the user's fault and the SQL text must not reach the client.
            throw new ServiceException(
                    "Sign-in is temporarily unavailable. Please try again later.",
                    ServiceException.INTERNAL_ERROR, e);
        }

        if (!PasswordHasher.matches(password, user.passwordHash())) {
            throw new ServiceException(BAD_CREDENTIALS, "INVALID_CREDENTIALS");
        }
        return sessions.create(user);
    }

    @Override
    public void logout(String sessionToken) {
        sessions.remove(sessionToken);
    }
}
