package edu.smartuniversity.server.services;

import edu.smartuniversity.server.security.PasswordHasher;
import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.security.SessionStore;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceImplTest {

    private static final String PASSWORD = "s3cret";

    private SessionStore sessions;
    private FakeUserDao userDao;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        sessions = new SessionStore();
        userDao = new FakeUserDao().add(new User(
                7, "sara", PasswordHasher.sha256Hex(PASSWORD), "Sara Ali", "sara@uni.edu", Role.STUDENT));
        authService = new AuthServiceImpl(userDao, () -> null, sessions);
    }

    @Test
    void validCredentialsStartASession() throws Exception {
        Session session = authService.login("sara", PASSWORD);

        assertFalse(session.token().isBlank());
        assertEquals(7, session.userId());
        assertEquals(Role.STUDENT, session.role());
        assertEquals("Sara Ali", session.user().fullName());
        assertTrue(sessions.find(session.token()).isPresent());
    }

    @Test
    void wrongPasswordIsRejected() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> authService.login("sara", "wrong"));

        assertEquals("INVALID_CREDENTIALS", error.errorCode());
        assertEquals("Invalid username or password.", error.getMessage());
        assertEquals(0, sessions.size());
    }

    @Test
    void unknownUserGivesTheSameMessageAsAWrongPassword() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> authService.login("nobody", PASSWORD));

        assertEquals("INVALID_CREDENTIALS", error.errorCode());
        assertEquals("Invalid username or password.", error.getMessage());
    }

    @Test
    void blankFieldsAreRejected() {
        ServiceException missingUser = assertThrows(ServiceException.class,
                () -> authService.login(" ", PASSWORD));
        ServiceException missingPassword = assertThrows(ServiceException.class,
                () -> authService.login("sara", ""));

        assertEquals("INVALID_REQUEST", missingUser.errorCode());
        assertEquals("INVALID_REQUEST", missingPassword.errorCode());
    }

    @Test
    void databaseConnectionFailureIsReportedSafely() {
        AuthServiceImpl failing = new AuthServiceImpl(userDao, () -> {
            throw new SQLException("Communications link failure: localhost:3306");
        }, sessions);

        ServiceException error = assertThrows(ServiceException.class,
                () -> failing.login("sara", PASSWORD));

        assertEquals("INTERNAL_ERROR", error.errorCode());
        assertFalse(error.getMessage().contains("3306"));
        assertFalse(error.getMessage().contains("Communications"));
    }

    @Test
    void logoutInvalidatesTheToken() throws Exception {
        Session session = authService.login("sara", PASSWORD);

        authService.logout(session.token());

        assertFalse(sessions.find(session.token()).isPresent());
    }

    @Test
    void logoutWithUnknownTokenIsIgnored() {
        authService.logout("no-such-token");

        assertEquals(0, sessions.size());
    }
}
