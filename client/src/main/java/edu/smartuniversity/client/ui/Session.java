package edu.smartuniversity.client.ui;

import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.protocol.ProtocolKeys;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * State of the signed-in user: the session token, the account summary and the role-specific id.
 *
 * <p><strong>Known protocol gap.</strong> {@code LOGIN} answers with {@code sessionToken} and
 * {@code userSummary} only (see {@code docs/protocol.md}), and {@code UserSummary} carries
 * {@code userId}, not {@code studentId} or {@code instructorId}. Student and instructor operations
 * do require those ids, so until the server adds them to the LOGIN data map the client reuses the
 * {@code userId} as the role id. This class is the single place that bridge lives; when
 * {@code AuthService} returns the real ids, {@link #signIn} picks them up and nothing else changes.</p>
 */
public final class Session {

    private String sessionToken;
    private UserSummary user;
    private Integer studentId;
    private Integer instructorId;

    /**
     * Records a successful login.
     *
     * @param sessionToken opaque token from the LOGIN response
     * @param user         account summary from the LOGIN response
     * @param loginData    the LOGIN response data map, read for optional {@code studentId} /
     *                     {@code instructorId} entries
     */
    public void signIn(String sessionToken, UserSummary user, Map<String, Object> loginData) {
        this.sessionToken = sessionToken;
        this.user = user;
        this.studentId = asInteger(loginData == null ? null : loginData.get(ProtocolKeys.STUDENT_ID));
        this.instructorId = asInteger(loginData == null ? null : loginData.get(ProtocolKeys.INSTRUCTOR_ID));
    }

    public void clear() {
        sessionToken = null;
        user = null;
        studentId = null;
        instructorId = null;
    }

    public boolean isSignedIn() {
        return sessionToken != null && user != null;
    }

    public String sessionToken() {
        return sessionToken;
    }

    public UserSummary user() {
        return user;
    }

    public Role role() {
        return user == null ? null : user.role();
    }

    /** Replaces the cached account summary after a profile or account update. */
    public void updateUser(UserSummary updated) {
        if (updated != null) {
            this.user = updated;
        }
    }

    /** The student id sent with student operations (see the class comment for the bridge). */
    public int studentId() {
        return studentId != null ? studentId : userId();
    }

    /** The instructor id sent with instructor operations (see the class comment for the bridge). */
    public int instructorId() {
        return instructorId != null ? instructorId : userId();
    }

    private int userId() {
        return user == null ? -1 : user.userId();
    }

    /** Request parameters every operation except LOGIN starts with. */
    public Map<String, Object> parameters() {
        Map<String, Object> parameters = new LinkedHashMap<>();
        if (sessionToken != null) {
            parameters.put(ProtocolKeys.SESSION_TOKEN, sessionToken);
        }
        return parameters;
    }

    private static Integer asInteger(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(value.toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
