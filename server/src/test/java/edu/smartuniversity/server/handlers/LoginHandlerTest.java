package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AuthService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginHandlerTest {

    private static final UserSummary SUMMARY =
            new UserSummary(7, "sara", "Sara Ali", "sara@uni.edu", Role.STUDENT);
    private static final Session SESSION = new Session("token-123", SUMMARY);

    @Test
    void successReturnsTokenAndUserSummary() throws Exception {
        LoginHandler handler = new LoginHandler(authServiceReturning(SESSION));

        Response response = handler.handle(
                Request.request(Operation.LOGIN,
                        ProtocolKeys.USERNAME, "sara",
                        ProtocolKeys.PASSWORD, "s3cret"),
                null);

        assertTrue(response.success());
        assertEquals("token-123", response.string(ProtocolKeys.SESSION_TOKEN));
        assertEquals(SUMMARY, response.get(ProtocolKeys.USER_SUMMARY));
        assertEquals("Signed in.", response.message());
    }

    @Test
    void missingPasswordIsAnInvalidRequest() throws Exception {
        LoginHandler handler = new LoginHandler(authServiceReturning(SESSION));

        Response response = handler.handle(
                Request.request(Operation.LOGIN, ProtocolKeys.USERNAME, "sara"), null);

        assertFalse(response.success());
        assertEquals("INVALID_REQUEST", response.string("errorCode"));
        assertFalse(response.message().contains("Missing required parameter"));
    }

    @Test
    void invalidCredentialsUseTheProtocolErrorCode() throws Exception {
        LoginHandler handler = new LoginHandler(authServiceThrowing(
                new ServiceException("Invalid username or password.", "INVALID_CREDENTIALS")));

        Response response = handler.handle(
                Request.request(Operation.LOGIN,
                        ProtocolKeys.USERNAME, "sara",
                        ProtocolKeys.PASSWORD, "wrong"),
                null);

        assertFalse(response.success());
        assertEquals("INVALID_CREDENTIALS", response.string("errorCode"));
        assertEquals("Invalid username or password.", response.message());
    }

    @Test
    void internalFailureSendsTheSafeMessageOnly() throws Exception {
        LoginHandler handler = new LoginHandler(authServiceThrowing(new ServiceException(
                "Sign-in is temporarily unavailable. Please try again later.",
                "INTERNAL_ERROR",
                new IllegalStateException("SQL: select * from users"))));

        Response response = handler.handle(
                Request.request(Operation.LOGIN,
                        ProtocolKeys.USERNAME, "sara",
                        ProtocolKeys.PASSWORD, "s3cret"),
                null);

        assertFalse(response.success());
        assertEquals("INTERNAL_ERROR", response.string("errorCode"));
        assertFalse(response.message().contains("SQL"));
        assertFalse(response.message().contains("users"));
        assertNotNull(response.message());
    }

    private static AuthService authServiceReturning(Session session) {
        return new AuthService() {
            @Override
            public Session login(String username, String password) {
                return session;
            }

            @Override
            public void logout(String sessionToken) {
                // Not used by these tests.
            }
        };
    }

    private static AuthService authServiceThrowing(ServiceException failure) {
        return new AuthService() {
            @Override
            public Session login(String username, String password) throws ServiceException {
                throw failure;
            }

            @Override
            public void logout(String sessionToken) {
                // Not used by these tests.
            }
        };
    }
}
