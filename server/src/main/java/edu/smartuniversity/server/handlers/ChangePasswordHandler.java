package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.dao.UserDao;
import edu.smartuniversity.server.security.PasswordHasher;
import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.ConnectionProvider;
import edu.smartuniversity.shared.models.User;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;

/**
 * Handles {@code CHANGE_PASSWORD}: the optional "password reset and improved authentication"
 * feature. The user proves they know the current password, and the new one is stored as a hash.
 */
public final class ChangePasswordHandler implements RequestHandler {

    private static final int MIN_LENGTH = 6;

    private final UserDao userDao;
    private final ConnectionProvider connections;

    public ChangePasswordHandler(UserDao userDao, ConnectionProvider connections) {
        this.userDao = userDao;
        this.connections = connections;
    }

    @Override
    public Response handle(Request request, Session session) {
        String oldPassword = request.string(ProtocolKeys.OLD_PASSWORD);
        String newPassword = request.string(ProtocolKeys.NEW_PASSWORD);

        if (oldPassword == null || oldPassword.isBlank()) {
            return Response.error("Enter your current password.",
                    Map.of("errorCode", "VALIDATION_ERROR"));
        }
        if (newPassword == null || newPassword.length() < MIN_LENGTH) {
            return Response.error("The new password must be at least " + MIN_LENGTH
                    + " characters.", Map.of("errorCode", "VALIDATION_ERROR"));
        }

        try (Connection connection = connections.open()) {
            User user = userDao.findById(connection, session.userId()).orElse(null);
            if (user == null) {
                return Response.error("Account not found.", Map.of("errorCode", "NOT_FOUND"));
            }
            if (!PasswordHasher.matches(oldPassword, user.passwordHash())) {
                return Response.error("Your current password is not correct.",
                        Map.of("errorCode", "INVALID_CREDENTIALS"));
            }
            User updated = new User(user.userId(), user.username(),
                    PasswordHasher.sha256Hex(newPassword), user.fullName(), user.email(),
                    user.role());
            userDao.update(connection, updated);
            return Response.ok("Password changed.");
        } catch (SQLException e) {
            return Response.error("Could not change the password.",
                    Map.of("errorCode", "INTERNAL_ERROR"));
        }
    }
}
