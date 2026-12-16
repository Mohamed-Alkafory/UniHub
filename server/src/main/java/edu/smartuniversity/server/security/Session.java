package edu.smartuniversity.server.security;

import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.UserSummary;

import java.util.Objects;

/**
 * One signed-in session: the opaque token the client sends back on every later request, plus the
 * account it belongs to.
 *
 * <p>The session is created on the server and is the only trustworthy source of identity. Handlers
 * must take the user id and role from here, never from parameters the client sent.</p>
 *
 * @param token random, unguessable string handed to the client by {@code LOGIN}
 * @param user  account summary of the signed-in user
 */
public record Session(String token, UserSummary user) {

    public Session {
        Objects.requireNonNull(token, "token");
        Objects.requireNonNull(user, "user");
    }

    public int userId() {
        return user.userId();
    }

    public Role role() {
        return user.role();
    }
}
