package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.PasswordHasher;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestDispatcherTest {

    private SessionStore sessions;

    @BeforeEach
    void setUp() {
        sessions = new SessionStore();
    }

    @Test
    void loginDoesNotNeedASession() {
        AtomicReference<Session> received = new AtomicReference<>();
        RequestDispatcher dispatcher = new RequestDispatcher(sessions)
                .with(Operation.LOGIN, (request, session) -> {
                    received.set(session);
                    return Response.ok("ok");
                });

        Response response = dispatcher.handle(Request.of(Operation.LOGIN));

        assertTrue(response.success());
        assertNull(received.get());
    }

    @Test
    void protectedOperationWithoutTokenIsRejected() {
        RequestDispatcher dispatcher = new RequestDispatcher(sessions)
                .with(Operation.GET_COURSES, (request, session) -> Response.ok("ok"));

        Response response = dispatcher.handle(Request.of(Operation.GET_COURSES));

        assertFalse(response.success());
        assertEquals("NOT_AUTHENTICATED", response.string("errorCode"));
    }

    @Test
    void unknownTokenIsRejected() {
        RequestDispatcher dispatcher = new RequestDispatcher(sessions)
                .with(Operation.GET_COURSES, (request, session) -> Response.ok("ok"));

        Response response = dispatcher.handle(
                Request.request(Operation.GET_COURSES, ProtocolKeys.SESSION_TOKEN, "made-up"));

        assertFalse(response.success());
        assertEquals("NOT_AUTHENTICATED", response.string("errorCode"));
    }

    @Test
    void aRoleThatMayNotCallTheOperationIsForbidden() {
        Session student = sessions.create(user(Role.STUDENT));
        RequestDispatcher dispatcher = new RequestDispatcher(sessions)
                .with(Operation.GET_USERS, (request, session) -> Response.ok("ok"));

        Response response = dispatcher.handle(
                Request.request(Operation.GET_USERS, ProtocolKeys.SESSION_TOKEN, student.token()));

        assertFalse(response.success());
        assertEquals("FORBIDDEN", response.string("errorCode"));
    }

    @Test
    void anAllowedRoleReachesTheHandler() {
        Session admin = sessions.create(user(Role.ADMIN));
        RequestDispatcher dispatcher = new RequestDispatcher(sessions)
                .with(Operation.GET_USERS, (request, session) ->
                        Response.ok("ok", java.util.Map.of("userId", session.userId())));

        Response response = dispatcher.handle(
                Request.request(Operation.GET_USERS, ProtocolKeys.SESSION_TOKEN, admin.token()));

        assertTrue(response.success());
        assertEquals(admin.userId(), response.integer("userId"));
    }

    @Test
    void handlerReceivesTheSessionIdentity() {
        Session instructor = sessions.create(user(Role.INSTRUCTOR));
        AtomicReference<Session> received = new AtomicReference<>();
        RequestDispatcher dispatcher = new RequestDispatcher(sessions)
                .with(Operation.UPDATE_GRADE, (request, session) -> {
                    received.set(session);
                    return Response.ok("ok");
                });

        dispatcher.handle(Request.request(
                Operation.UPDATE_GRADE,
                ProtocolKeys.SESSION_TOKEN, instructor.token(),
                ProtocolKeys.STUDENT_ID, 999));

        assertEquals(instructor.userId(), received.get().userId());
        assertEquals(Role.INSTRUCTOR, received.get().role());
    }

    @Test
    void anOperationWithoutAHandlerSaysNotImplemented() {
        Session student = sessions.create(user(Role.STUDENT));
        RequestDispatcher dispatcher = new RequestDispatcher(sessions);

        Response response = dispatcher.handle(
                Request.request(Operation.GET_COURSES, ProtocolKeys.SESSION_TOKEN, student.token()));

        assertFalse(response.success());
        assertEquals("Not implemented: GET_COURSES", response.message());
        assertEquals("NOT_IMPLEMENTED", response.string("errorCode"));
    }

    @Test
    void handlerFailureDoesNotLeakTheExceptionText() {
        Session student = sessions.create(user(Role.STUDENT));
        RequestDispatcher dispatcher = new RequestDispatcher(sessions)
                .with(Operation.GET_COURSES, (request, session) -> {
                    throw new IllegalStateException("SQL: select password_hash from users");
                });

        Response response = dispatcher.handle(
                Request.request(Operation.GET_COURSES, ProtocolKeys.SESSION_TOKEN, student.token()));

        assertFalse(response.success());
        assertEquals("Operation failed.", response.message());
        assertEquals("INTERNAL_ERROR", response.string("errorCode"));
    }

    @Test
    void logoutDoesNotNeedASessionBecauseUnknownTokensAreIgnored() {
        RequestDispatcher dispatcher = new RequestDispatcher(sessions)
                .with(Operation.LOGOUT, (request, session) -> Response.ok("Signed out."));

        Response response = dispatcher.handle(Request.of(Operation.LOGOUT));

        assertTrue(response.success());
    }

    @Test
    void loginThenAProtectedOperationWorksEndToEnd() throws Exception {
        String password = "s3cret";
        FakeUserDao userDao = new FakeUserDao().add(new User(
                7, "sara", PasswordHasher.sha256Hex(password), "Sara Ali", "sara@uni.edu", Role.STUDENT));
        AuthServiceImpl authService = new AuthServiceImpl(userDao, () -> null, sessions);
        RequestDispatcher dispatcher = new RequestDispatcher(sessions)
                .with(Operation.LOGIN, new LoginHandler(authService))
                .with(Operation.GET_COURSES, (request, session) ->
                        Response.ok("ok", java.util.Map.of("userId", session.userId())));

        Response login = dispatcher.handle(Request.request(
                Operation.LOGIN,
                ProtocolKeys.USERNAME, "sara",
                ProtocolKeys.PASSWORD, password));
        assertTrue(login.success());

        Response courses = dispatcher.handle(Request.request(
                Operation.GET_COURSES,
                ProtocolKeys.SESSION_TOKEN, login.string(ProtocolKeys.SESSION_TOKEN)));

        assertTrue(courses.success());
        assertEquals(7, courses.integer("userId"));
    }

    private static User user(Role role) {
        return new User(42, "user", "hash", "Test User", "user@uni.edu", role);
    }
}
