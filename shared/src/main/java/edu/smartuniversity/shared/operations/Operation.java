package edu.smartuniversity.shared.operations;

/**
 * Every action the client can ask the server to perform.
 *
 * <p>Each constant maps to rows in {@code docs/protocol.md}. Add a new operation only when the
 * requirements demand it, and document its request fields, response fields and errors there.</p>
 *
 * <p>Authentication: every operation except {@link #LOGIN} requires a server-side session.
 * The session token travels in the {@code sessionToken} request parameter.</p>
 */
public enum Operation {
    // Authentication
    LOGIN,
    LOGOUT,

    // Student
    GET_PROFILE,
    UPDATE_PROFILE,
    GET_COURSES,
    GET_COURSE_DETAILS,
    REGISTER_COURSE,
    DROP_COURSE,
    GET_MY_COURSES,
    VIEW_GRADES,

    // Instructor
    GET_ASSIGNED_COURSES,
    GET_CLASS_LIST,
    GET_COURSE_ENROLLMENT,
    UPDATE_GRADE,

    // Administrator
    GET_USERS,
    CREATE_USER,
    UPDATE_USER,
    DELETE_USER,
    CREATE_COURSE,
    UPDATE_COURSE,
    DELETE_COURSE,
    ASSIGN_INSTRUCTOR,
    GET_REGISTRATION_SUMMARY,

    // Optional advanced features (bonus)
    GET_CONNECTED_USERS,
    SEND_MESSAGE,
    GET_MESSAGES,
    GET_CHAT_CONTACTS,
    GET_NOTIFICATIONS,
    EXPORT_REGISTRATION_REPORT,
    CHANGE_PASSWORD,
    GET_AUDIT_LOG
}
