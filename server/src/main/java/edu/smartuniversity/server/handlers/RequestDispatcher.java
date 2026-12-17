package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.audit.AuditLog;
import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.security.SessionStore;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Routes an incoming request to its handler and enforces the session and role rules from
 * {@code docs/protocol.md}:
 *
 * <ul>
 *   <li>{@code LOGIN} is the only operation that works without a session.</li>
 *   <li>{@code LOGOUT} is always accepted, so an unknown token can still be discarded.</li>
 *   <li>Every other operation needs a valid {@code sessionToken} and a role allowed to call it.</li>
 * </ul>
 *
 * <p>The session is resolved once here and handed to the handler; handlers never trust identity
 * ids sent by the client. Errors carry the codes documented in {@code docs/protocol.md}.</p>
 */
public final class RequestDispatcher {

    private static final String ERROR_CODE = "errorCode";

    private final Map<Operation, RequestHandler> handlers;
    private final Map<Operation, Set<Role>> roles;
    private final SessionStore sessions;

    public RequestDispatcher(SessionStore sessions) {
        this(Map.of(), defaultRoles(), sessions);
    }

    /**
     * Convenience constructor used by the default server wiring. It starts with an empty session
     * store; use {@link #RequestDispatcher(SessionStore)} when the store is shared with the
     * authentication service.
     */
    public RequestDispatcher() {
        this(new SessionStore());
    }

    private RequestDispatcher(Map<Operation, RequestHandler> handlers,
                              Map<Operation, Set<Role>> roles,
                              SessionStore sessions) {
        this.handlers = Map.copyOf(handlers);
        this.roles = Map.copyOf(roles);
        this.sessions = Objects.requireNonNull(sessions, "sessions");
    }

    /** Returns a dispatcher with one additional handler registered. */
    public RequestDispatcher with(Operation operation, RequestHandler handler) {
        Map<Operation, RequestHandler> copy = new EnumMap<>(Operation.class);
        copy.putAll(handlers);
        copy.put(operation, handler);
        return new RequestDispatcher(copy, roles, sessions);
    }

    /** Returns true when a handler is registered for the operation. Visible for tests. */
    public boolean supports(Operation operation) {
        return handlers.containsKey(operation);
    }

    public Response handle(Request request) {
        Objects.requireNonNull(request, "request");
        Operation operation = request.operation();

        if (operation == Operation.LOGIN) {
            Response loginResponse = invoke(request, null);
            AuditLog.get().record(String.valueOf(request.string(ProtocolKeys.USERNAME)),
                    operation.name(), loginResponse.success());
            return loginResponse;
        }

        Session session = sessions.find(request.string(ProtocolKeys.SESSION_TOKEN)).orElse(null);

        if (operation != Operation.LOGOUT) {
            if (session == null) {
                return Response.error("Please sign in.", Map.of(ERROR_CODE, "NOT_AUTHENTICATED"));
            }
            Set<Role> allowed = roles.getOrDefault(operation, Set.of());
            if (!allowed.contains(session.role())) {
                return Response.error(
                        "You are not allowed to perform this operation.",
                        Map.of(ERROR_CODE, "FORBIDDEN"));
            }
        }

        Response response = invoke(request, session);
        AuditLog.get().record(session == null ? "anonymous" : session.user().username(),
                operation.name(), response.success());
        return response;
    }

    private Response invoke(Request request, Session session) {
        RequestHandler handler = handlers.get(request.operation());
        if (handler == null) {
            return Response.error(
                    "Not implemented: " + request.operation(),
                    Map.of(ERROR_CODE, "NOT_IMPLEMENTED"));
        }
        try {
            return handler.handle(request, session);
        } catch (Exception e) {
            // Never expose exception text: it can contain SQL, file paths or stack details.
            return Response.error("Operation failed.", Map.of(ERROR_CODE, "INTERNAL_ERROR"));
        }
    }

    /**
     * Which roles may call each operation, taken from {@code docs/requirements.md} (student,
     * instructor and administrator features) and {@code docs/protocol.md}. {@code LOGIN} and
     * {@code LOGOUT} are absent because they are handled before this table is used.
     */
    private static Map<Operation, Set<Role>> defaultRoles() {
        Map<Operation, Set<Role>> map = new EnumMap<>(Operation.class);

        Set<Role> student = Set.of(Role.STUDENT);
        for (Operation operation : List.of(
                Operation.GET_PROFILE,
                Operation.UPDATE_PROFILE,
                Operation.GET_COURSE_DETAILS,
                Operation.REGISTER_COURSE,
                Operation.DROP_COURSE,
                Operation.GET_MY_COURSES,
                Operation.VIEW_GRADES,
                Operation.SEND_MESSAGE,
                Operation.GET_MESSAGES,
                Operation.GET_NOTIFICATIONS,
                Operation.CHANGE_PASSWORD)) {
            map.put(operation, student);
        }
        // Students browse the catalogue; administrators need the same list to manage courses.
        map.put(Operation.GET_COURSES, Set.of(Role.STUDENT, Role.ADMIN));

        Set<Role> instructor = Set.of(Role.INSTRUCTOR);
        for (Operation operation : List.of(
                Operation.GET_ASSIGNED_COURSES,
                Operation.GET_CLASS_LIST,
                Operation.GET_COURSE_ENROLLMENT,
                Operation.UPDATE_GRADE,
                Operation.SEND_MESSAGE,
                Operation.GET_MESSAGES,
                Operation.GET_NOTIFICATIONS,
                Operation.CHANGE_PASSWORD)) {
            map.put(operation, instructor);
        }

        Set<Role> admin = Set.of(Role.ADMIN);
        for (Operation operation : List.of(
                Operation.GET_USERS,
                Operation.CREATE_USER,
                Operation.UPDATE_USER,
                Operation.DELETE_USER,
                Operation.CREATE_COURSE,
                Operation.UPDATE_COURSE,
                Operation.DELETE_COURSE,
                Operation.ASSIGN_INSTRUCTOR,
                Operation.GET_REGISTRATION_SUMMARY,
                Operation.GET_CONNECTED_USERS,
                Operation.GET_NOTIFICATIONS,
                Operation.CHANGE_PASSWORD,
                Operation.EXPORT_REGISTRATION_REPORT,
                Operation.GET_AUDIT_LOG)) {
            map.put(operation, admin);
        }

        // The chat is between students and instructors, so both roles are set once here; putting
        // the same operation in both loops above would leave only the last one applied.
        map.put(Operation.SEND_MESSAGE, Set.of(Role.STUDENT, Role.INSTRUCTOR));
        map.put(Operation.GET_MESSAGES, Set.of(Role.STUDENT, Role.INSTRUCTOR));
        map.put(Operation.GET_CHAT_CONTACTS, Set.of(Role.STUDENT, Role.INSTRUCTOR));

        // Shared by every signed-in role, so these are set once after the per-role loops.
        map.put(Operation.GET_NOTIFICATIONS, Set.of(Role.STUDENT, Role.INSTRUCTOR, Role.ADMIN));
        map.put(Operation.CHANGE_PASSWORD, Set.of(Role.STUDENT, Role.INSTRUCTOR, Role.ADMIN));

        return map;
    }
}
