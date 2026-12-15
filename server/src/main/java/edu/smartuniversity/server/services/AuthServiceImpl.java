package edu.smartuniversity.server.services;

import edu.smartuniversity.server.connection.ConnectionFactory;
import edu.smartuniversity.server.dao.UserDao;
import edu.smartuniversity.server.dao.impl.UserDaoImpl;
import edu.smartuniversity.server.security.PasswordHasher;
import edu.smartuniversity.shared.models.User;
import edu.smartuniversity.shared.models.UserSummary;

import java.sql.Connection;
import java.util.Optional;

public final class AuthServiceImpl implements AuthService {

    private final ConnectionFactory connectionFactory;
    private final UserDao userDao;
    private final SessionManager sessionManager;

    public AuthServiceImpl(ConnectionFactory connectionFactory, SessionManager sessionManager) {
        this.connectionFactory = connectionFactory;
        this.sessionManager = sessionManager;
        this.userDao = new UserDaoImpl();
    }

    @Override
    public User authenticate(String username, String password) throws ServiceException {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new ServiceException("INVALID_REQUEST", "Username and password are required");
        }
        try (Connection conn = connectionFactory.openConnection()) {
            Optional<User> maybe = userDao.findByUsername(conn, username.trim());
            if (maybe.isEmpty()) {
                throw new ServiceException("INVALID_CREDENTIALS", "Invalid username or password");
            }
            User user = maybe.get();
            if (!PasswordHasher.matches(password, user.passwordHash())) {
                throw new ServiceException("INVALID_CREDENTIALS", "Invalid username or password");
            }
            return user;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("INTERNAL_ERROR", "Authentication failed", e);
        }
    }

    public String loginAndCreateSession(String username, String password) throws ServiceException {
        User user = authenticate(username, password);
        UserSummary summary = new UserSummary(user.userId(), user.username(), user.fullName(), user.email(), user.role());
        return sessionManager.createSession(user.userId(), summary);
    }

    public SessionManager.Session requireSession(String sessionToken) throws ServiceException {
        Optional<SessionManager.Session> s = sessionManager.getSession(sessionToken);
        if (s.isEmpty()) {
            throw new ServiceException("NOT_AUTHENTICATED", "Missing or invalid session");
        }
        return s.get();
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    @Override
    public void logout(String sessionToken) {
        sessionManager.invalidate(sessionToken);
    }
}
