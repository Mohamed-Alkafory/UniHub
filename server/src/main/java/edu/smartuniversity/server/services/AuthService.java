package edu.smartuniversity.server.services;

import edu.smartuniversity.server.security.Session;

/**
 * Authenticates users and manages server-side sessions.
 *
 * <p>Passwords are compared through {@code PasswordHasher}; on success a session token is created
 * and returned to the client.</p>
 */
public interface AuthService {

    /**
     * Checks the credentials and, when they are valid, starts a session.
     *
     * @return the new session, including its token and the user's summary
     * @throws ServiceException with {@code INVALID_CREDENTIALS} when the username or password is
     *                          wrong, or {@code INVALID_REQUEST} when a field is blank
     */
    Session login(String username, String password) throws ServiceException;

    /** Invalidates a session token. Never fails for an unknown token. */
    void logout(String sessionToken);
}
