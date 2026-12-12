package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.User;

/**
 * Authenticates users and manages server-side sessions.
 *
 * <p>TODO(logic): implement in the services layer. Passwords are compared through
 * {@code PasswordHasher}; on success a session token is created and returned to the client.</p>
 */
public interface AuthService {

    /**
     * @return the authenticated user
     * @throws ServiceException when the username or password is invalid
     */
    User authenticate(String username, String password) throws ServiceException;

    /** Invalidates a session token. Never fails for an unknown token. */
    void logout(String sessionToken);
}
