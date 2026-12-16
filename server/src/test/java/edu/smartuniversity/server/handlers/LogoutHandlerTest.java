package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.security.SessionStore;
import edu.smartuniversity.server.services.AuthServiceImpl;
import edu.smartuniversity.server.services.FakeUserDao;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.User;
import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogoutHandlerTest {

    private static final User USER =
            new User(7, "sara", "hash", "Sara Ali", "sara@uni.edu", Role.STUDENT);

    @Test
    void removesTheSessionOfTheToken() {
        SessionStore sessions = new SessionStore();
        AuthServiceImpl authService = new AuthServiceImpl(new FakeUserDao(), () -> null, sessions);
        Session session = sessions.create(USER);
        LogoutHandler handler = new LogoutHandler(authService);

        Response response = handler.handle(
                Request.request(Operation.LOGOUT, ProtocolKeys.SESSION_TOKEN, session.token()),
                session);

        assertTrue(response.success());
        assertFalse(sessions.find(session.token()).isPresent());
    }

    @Test
    void unknownTokenStillSucceeds() {
        SessionStore sessions = new SessionStore();
        LogoutHandler handler = new LogoutHandler(
                new AuthServiceImpl(new FakeUserDao(), () -> null, sessions));

        Response response = handler.handle(
                Request.request(Operation.LOGOUT, ProtocolKeys.SESSION_TOKEN, "unknown"), null);

        assertTrue(response.success());
        assertEquals(0, sessions.size());
    }
}
