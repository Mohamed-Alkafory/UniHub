package edu.smartuniversity.shared.protocol;

import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.User;
import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodecTest {

    @Test
    void requestRoundTrips() throws IOException {
        Request original = Request.request(Operation.REGISTER_COURSE,
                ProtocolKeys.USERNAME, "student1",
                ProtocolKeys.COURSE_ID, 7,
                ProtocolKeys.SESSION_TOKEN, "abc");

        Request decoded = writeAndReadRequest(original);

        assertEquals(original.operation(), decoded.operation());
        assertEquals(original.parameters(), decoded.parameters());
    }

    @Test
    void responseWithNestedModelsRoundTrips() throws IOException {
        User user = new User(1, "admin", "hash", "Admin User", "admin@example.edu", Role.ADMIN);
        CourseDetails details = new CourseDetails(3, "Databases", "SQL and JDBC", 30, null,
                null, "Mon 09:00", 12, 18);
        Response original = Response.ok("listed", Map.of(
                ProtocolKeys.USER, user,
                ProtocolKeys.COURSES, List.of(details),
                ProtocolKeys.STATUS, EnrollmentStatus.ENROLLED));

        Response decoded = writeAndReadResponse(original);

        assertTrue(decoded.success());
        assertEquals("listed", decoded.message());
        assertEquals(user, decoded.data().get(ProtocolKeys.USER));
        assertEquals(List.of(details), decoded.data().get(ProtocolKeys.COURSES));
        assertEquals(EnrollmentStatus.ENROLLED, decoded.data().get(ProtocolKeys.STATUS));
    }

    @Test
    void errorResponseRoundTrips() throws IOException {
        Response decoded = writeAndReadResponse(Response.error("Not implemented: LOGIN"));

        assertFalse(decoded.success());
        assertEquals("Not implemented: LOGIN", decoded.message());
        assertTrue(decoded.data().isEmpty());
    }

    private static Request writeAndReadRequest(Request request) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(buffer)) {
            Codec.writeRequest(out, request);
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(buffer.toByteArray()))) {
            return Codec.readRequest(in);
        }
    }

    private static Response writeAndReadResponse(Response response) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(buffer)) {
            Codec.writeResponse(out, response);
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(buffer.toByteArray()))) {
            return Codec.readResponse(in);
        }
    }
}
